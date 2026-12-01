package nl.townsandkingdoms.wildshape.test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import nl.townsandkingdoms.wildshape.concurrent.cache.CacheEntry;
import nl.townsandkingdoms.wildshape.concurrent.cache.CacheManager;
import nl.townsandkingdoms.wildshape.concurrent.cache.map.StampedLongMap;
import nl.townsandkingdoms.wildshape.world.worldgen.GeneratorContext;
import nl.townsandkingdoms.wildshape.world.worldgen.tile.Size;
import nl.townsandkingdoms.wildshape.world.worldgen.tile.Tile;
import nl.townsandkingdoms.wildshape.world.worldgen.tile.TileCache;
import nl.townsandkingdoms.wildshape.world.worldgen.tile.TileGenerator;
import nl.townsandkingdoms.wildshape.world.worldgen.util.PosUtil;

/**
 * The tile cache lets a tile go once every chunk of it is done with it, and doesn't keep tiles that failed (audit,
 * discussion #12: a failed tile failed everyone who asked for it, and kept itself from expiring).
 */
public class TileCacheTest {
	private static final int TILE_SIZE = 3;

	@BeforeAll
	static void bootstrap() {
		TestBootstrap.init();
	}

	@Test
	void aFailedTileIsMadeAgain() {
		TileGenerator generator = context().generator;
		AtomicInteger calls = new AtomicInteger();
		TileGenerator failingOnce = new TileGenerator(null, null, TILE_SIZE, 1, 1) {
			@Override
			public CompletableFuture<Tile> generate(int tileX, int tileZ) {
				if (calls.getAndIncrement() == 0) {
					return CompletableFuture.failedFuture(new IllegalStateException("first try fails"));
				}
				return generator.generate(tileX, tileZ);
			}
		};
		TileCache cache = new TileCache(TILE_SIZE, false, failingOnce);
		assertThrows(RuntimeException.class, () -> cache.provide(2, 5));
		assertNull(cache.provideIfPresent(2, 5), "the failed tile stayed in the cache");
		assertNotNull(cache.provide(2, 5));
	}

	@Test
	void completedFailureIsACacheMissForAnOptionalLookup() {
		var map = new StampedLongMap<CacheEntry<Object>>(16);
		var entries = CacheManager.createCache(16, Long.MAX_VALUE, 20, TimeUnit.MINUTES, ignored -> map);
		var generator = mock(TileGenerator.class);
		try (entries; var factory = mockStatic(CacheManager.class)) {
			factory.when(() -> CacheManager.<CacheEntry<Object>>createCache(anyInt(), anyLong(), anyLong(),
					any(), any(), any())).thenReturn(entries);
			try (var cache = new TileCache(TILE_SIZE, false, generator)) {
				// Simulate a probe that obtained the entry before a concurrent failed request removed it.
				map.put(PosUtil.pack(2, 5), CacheEntry.supply(
						CompletableFuture.failedFuture(new IllegalStateException("test tile failure"))));
				assertNull(cache.provideIfPresent(2, 5));
				verifyNoInteractions(generator);
			}
		}
	}

	@Test
	void closingTheTileCacheReleasesTilesWithoutRecyclingOrRepublishingThem() {
		var generator = mock(TileGenerator.class);
		var tile = mockTile();
		var pending = new CompletableFuture<Tile>();
		when(generator.generate(0, 0)).thenReturn(CompletableFuture.completedFuture(tile));
		when(generator.generate(1, 0)).thenReturn(pending);
		var cache = new TileCache(TILE_SIZE, true, generator);
		try (cache) {
			assertSame(tile, cache.provide(0, 0));
			cache.queue(1, 0);
			assertEquals(2, cache.retainedTileCount());
		} finally {
			pending.complete(tile);
		}
		assertEquals(0, cache.retainedTileCount());
		verify(tile, never()).close();
	}

	@Test
	void aChunkDoneTwiceCountsOnce() {
		TileCache cache = new TileCache(TILE_SIZE, false, context().generator);
		int tileX = -1;
		int tileZ = 4;
		Tile tile = cache.provide(tileX, tileZ);
		int chunks = 1 << TILE_SIZE;
		int firstX = tileX * chunks;
		int firstZ = tileZ * chunks;
		for (int i = 0; i < chunks * chunks; i++) {
			cache.dropAtChunk(firstX + 3, firstZ + 6);
		}
		assertSame(tile, cache.provideIfPresent(tileX, tileZ), "one chunk done many times let the tile go");

		for (int z = 0; z < chunks; z++) {
			for (int x = 0; x < chunks; x++) {
				cache.dropAtChunk(firstX + x, firstZ + z);
			}
		}
		assertNull(cache.provideIfPresent(tileX, tileZ), "every chunk is done, but the tile stayed");
		assertTrue(tile.lookup(firstX << 4, firstZ << 4).height > 0,
				"finishing chunks reset published cells still held by a column reader");
	}

	@Test
	void partialTilesAreBoundedWithoutInvalidatingExistingReaders() {
		TileCache cache = new TileCache(TILE_SIZE, false, context().generator, 2);
		Tile retained = cache.provide(0, 0);
		float height = retained.lookup(4, 4).height;
		for (int x = 1; x <= 8; x++) cache.provide(x, 0);
		assertTrue(cache.retainedTileCount() <= 2, "lookup-only tiles accumulated without a limit");
		assertNull(cache.provideIfPresent(0, 0));
		assertEquals(height, retained.lookup(4, 4).height, "eviction recycled a reader's cells");
		assertEquals(height, cache.provide(0, 0).lookup(4, 4).height, "regeneration changed terrain");
	}

	@Test
	void completedPrefetchesAreTrimmedWithoutAnotherLookup() {
		TileGenerator generator = mock(TileGenerator.class);
		TileCache cache = new TileCache(TILE_SIZE, true, generator, 1);
		Tile tile = mockTile();
		List<CompletableFuture<Tile>> futures = pendingTiles(generator, 3);
		try {
			cache.queue(0, 0);
			cache.queue(1, 0);
			cache.queue(2, 0);
			assertEquals(3, cache.retainedTileCount(), "the three tiles are still in flight");

			futures.forEach(future -> future.complete(tile));
			assertEquals(1, cache.retainedTileCount(), "the completed tiles exceeded the retention limit");
			verify(tile, never()).close();
		} finally {
			futures.forEach(future -> future.complete(tile));
		}
	}

	@Test
	void prefetchBudgetIsSharedAcrossContextsAndDoesNotBlockDemand() {
		TileGenerator firstGenerator = mock(TileGenerator.class);
		TileGenerator secondGenerator = mock(TileGenerator.class);
		TileCache firstCache = new TileCache(TILE_SIZE, true, firstGenerator);
		TileCache secondCache = new TileCache(TILE_SIZE, true, secondGenerator);
		Tile tile = mockTile();
		List<CompletableFuture<Tile>> firstFutures = pendingTiles(firstGenerator, 3);
		List<CompletableFuture<Tile>> secondFutures = pendingTiles(secondGenerator, 3);
		try {
			firstCache.queue(0, 0);
			firstCache.queue(1, 0);
			firstCache.queue(0, 0);
			secondCache.queue(0, 0);
			secondCache.queue(1, 0);
			firstCache.queue(2, 0);
			secondCache.queue(2, 0);
			verify(firstGenerator).generate(0, 0);
			verify(firstGenerator).generate(1, 0);
			verify(secondGenerator).generate(0, 0);
			verify(secondGenerator).generate(1, 0);
			verify(firstGenerator, never()).generate(2, 0);
			verify(secondGenerator, never()).generate(2, 0);

			secondFutures.get(2).complete(tile);
			assertTimeoutPreemptively(Duration.ofSeconds(5), () -> assertSame(tile, secondCache.provide(2, 0)));
			verify(secondGenerator).generate(2, 0);
		} finally {
			firstFutures.forEach(future -> future.complete(tile));
			secondFutures.forEach(future -> future.complete(tile));
		}
	}

	@Test
	void successAndFailureBothReleasePrefetchPermits() {
		TileGenerator generator = mock(TileGenerator.class);
		TileCache cache = new TileCache(TILE_SIZE, true, generator);
		Tile tile = mockTile();
		List<CompletableFuture<Tile>> futures = pendingTiles(generator, 6);
		try {
			for (int x = 0; x < 4; x++) cache.queue(x, 0);
			cache.queue(4, 0);
			verify(generator, never()).generate(4, 0);

			futures.get(0).complete(tile);
			cache.queue(4, 0);
			verify(generator).generate(4, 0);
			cache.queue(5, 0);
			verify(generator, never()).generate(5, 0);

			futures.get(1).completeExceptionally(new IllegalStateException("test tile failure"));
			cache.queue(5, 0);
			verify(generator).generate(5, 0);
		} finally {
			futures.forEach(future -> future.complete(tile));
		}
	}

	private static Tile mockTile() {
		Tile tile = mock(Tile.class);
		when(tile.getChunkSize()).thenReturn(Size.chunks(TILE_SIZE, 1));
		return tile;
	}

	private static List<CompletableFuture<Tile>> pendingTiles(TileGenerator generator, int count) {
		List<CompletableFuture<Tile>> futures = new ArrayList<>(count);
		for (int x = 0; x < count; x++) {
			CompletableFuture<Tile> future = new CompletableFuture<>();
			when(generator.generate(x, 0)).thenReturn(future);
			futures.add(future);
		}
		return futures;
	}

	private static GeneratorContext context() {
		return GeneratorContext.makeCached(BuiltinPresetRenderTest.presets().get("default").get(), PresetRenderer.SEED, TILE_SIZE, 1, false);
	}
}
