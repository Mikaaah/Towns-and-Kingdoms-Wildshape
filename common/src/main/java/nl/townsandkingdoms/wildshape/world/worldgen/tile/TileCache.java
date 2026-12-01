package nl.townsandkingdoms.wildshape.world.worldgen.tile;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLongArray;

import org.jetbrains.annotations.Nullable;

import nl.townsandkingdoms.wildshape.concurrent.cache.Cache;
import nl.townsandkingdoms.wildshape.concurrent.cache.CacheEntry;
import nl.townsandkingdoms.wildshape.concurrent.cache.CacheManager;
import nl.townsandkingdoms.wildshape.concurrent.cache.map.StampedLongMap;
import nl.townsandkingdoms.wildshape.world.worldgen.util.PosUtil;

public class TileCache implements TileFactory, AutoCloseable {
	private static final int IDLE_TIMEOUT_SECONDS = 120;
	private static final int EXPIRATION_CHECK_SECONDS = 5;
	// All generator contexts share the worldgen executor and its memory budget.
	private static final Semaphore PREFETCH_SLOTS = new Semaphore(4);

	private int tileSize;
	private boolean queue;
	private Cache<CacheEntry<Entry>> cache;
	private TileGenerator generator;
	private final int retainedTileLimit;

	public TileCache(int tileSize, boolean queue, TileGenerator generator) {
		this(tileSize, queue, generator, Math.max(2, Integer.getInteger("wildshape.tileCacheLimit", 64)));
	}

	public TileCache(int tileSize, boolean queue, TileGenerator generator, int retainedTileLimit) {
		this.tileSize = tileSize;
		this.queue = queue;
		this.retainedTileLimit = Math.max(1, retainedTileLimit);
		// Published cells may be held by readers outside the cache. Forgetting an
		// entry must never reset/recycle its arrays while those readers are active.
		this.cache = CacheManager.createCache(256, IDLE_TIMEOUT_SECONDS, EXPIRATION_CHECK_SECONDS, TimeUnit.SECONDS,
				StampedLongMap::new, CacheEntry::isDone);
		this.generator = generator;
	}

	public TileGenerator getGenerator() {
		return this.generator;
	}

	@Nullable
	public Tile provideIfPresent(int tileX, int tileZ) {
		@Nullable
		CacheEntry<Entry> entry = this.cache.get(PosUtil.pack(tileX, tileZ));
		if (entry == null || !entry.isDone()) return null;
		try {
			return entry.get().tile;
		} catch (RuntimeException failed) {
			// A probe can still hold an entry that failed after it was read from the cache.
			return null;
		}
	}

	@Nullable
	public Tile provideAtChunkIfPresent(int chunkX, int chunkZ) {
		return this.provideIfPresent(this.chunkToTile(chunkX), this.chunkToTile(chunkZ));
	}

	@Override
	public Tile provide(int tileX, int tileZ) {
		return this.computeEntry(tileX, tileZ, false).get().tile;
	}

	@Override
	public void queue(int tileX, int tileZ) {
		if (this.queue) {
			this.computeEntry(tileX, tileZ, true);
		}
	}

	@Override
	public void dropAtChunk(int chunkX, int chunkZ) {
		long packedTilePos = PosUtil.pack(this.chunkToTile(chunkX), this.chunkToTile(chunkZ));
		CacheEntry<Entry> entry = this.cache.get(packedTilePos);
		if(entry != null && entry.get().drop(chunkX, chunkZ)) {
			// Identity removal cannot discard a replacement installed concurrently.
			// A late column reader can still hold this tile: leave its arrays to GC.
			this.cache.forget(entry);
		}
	}

	public int retainedTileCount() {
		return this.cache.size();
	}

	@Override
	public void close() {
		this.cache.close();
	}

	@Override
	public int chunkToTile(int chunkCoord) {
		return chunkCoord >> this.tileSize;
	}

	@Nullable
	private CacheEntry<Entry> computeEntry(int tileX, int tileZ, boolean prefetch) {
		long key = PosUtil.pack(tileX, tileZ);
		CacheEntry<Entry> cached = this.cache.get(key);
		if (cached != null) {
			return cached;
		}
		if (prefetch && !PREFETCH_SLOTS.tryAcquire()) {
			return null;
		}

		CompletableFuture<Entry> result = new CompletableFuture<>();
		CacheEntry<Entry> requested = CacheEntry.supply(result);
		CacheEntry<Entry> entry = this.cache.computeIfAbsent(key, ignored -> requested);
		if (entry != requested) {
			if (prefetch) PREFETCH_SLOTS.release();
			return entry;
		}

		// Publish the shared request before submitting work. Completion can run
		// inline and must never reenter the map while it holds its write lock.
		try {
			this.generator.generate(tileX, tileZ).thenApply(Entry::new).whenComplete((generated, failure) ->
					this.finishGeneration(entry, result, generated, failure, prefetch));
		} catch (RuntimeException | Error failure) {
			this.finishGeneration(entry, result, null, failure, prefetch);
			throw failure;
		}
		return entry;
	}

	private void finishGeneration(CacheEntry<Entry> entry, CompletableFuture<Entry> result, Entry generated,
			Throwable failure, boolean prefetch) {
		try {
			if (failure == null) {
				try {
					this.publish(entry, result, generated);
					return;
				} catch (RuntimeException | Error publishFailure) {
					failure = publishFailure;
				}
			}
			// Remove only this request so the next lookup can retry the failed tile.
			this.cache.forget(entry);
			result.completeExceptionally(failure);
		} finally {
			if (prefetch) PREFETCH_SLOTS.release();
		}
	}

	private synchronized void publish(CacheEntry<Entry> entry, CompletableFuture<Entry> result, Entry generated) {
		// Trim before waking this request's readers. Keep the newly generated tile
		// and reclaim only entries whose cached result is already available.
		this.cache.trimWithoutClosing(this.retainedTileLimit, other -> other != entry && other.isDone());
		// Start the idle timeout at completion, even if a prefetch was never read.
		entry.touch();
		result.complete(generated);
	}

	private class Entry {
		private AtomicInteger refCount;
		// The chunks done with a tile, one bit each. Repeated feature passes count
		// once; finishing the full tile releases its cache entry before the capacity limit.
		private AtomicLongArray dropped;
		private int chunkCount;
		private Tile tile;

		public Entry(Tile tile) {
			int tileSize = tile.getChunkSize().size();
			this.refCount = new AtomicInteger();
			this.chunkCount = tileSize * tileSize;
			this.dropped = new AtomicLongArray((this.chunkCount + 63) >> 6);
			this.tile = tile;
		}

		// whether every chunk of the tile is done with it; true once only
		public boolean drop(int chunkX, int chunkZ) {
			Size size = this.tile.getChunkSize();
			int index = size.mask(chunkZ) * size.size() + size.mask(chunkX);
			long bit = 1L << (index & 63);
			if((this.dropped.getAndAccumulate(index >> 6, bit, (bits, chunk) -> bits | chunk) & bit) != 0L) {
				return false;
			}
			return this.refCount.incrementAndGet() == this.chunkCount;
		}
	}
}
