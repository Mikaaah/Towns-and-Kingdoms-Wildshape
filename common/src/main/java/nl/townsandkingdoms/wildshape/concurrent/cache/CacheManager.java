package nl.townsandkingdoms.wildshape.concurrent.cache;

import java.util.concurrent.TimeUnit;
import java.util.function.IntFunction;
import java.util.function.Predicate;

import nl.townsandkingdoms.wildshape.concurrent.cache.map.LongMap;
import nl.townsandkingdoms.wildshape.concurrent.cache.map.StampedBoundLongMap;

public class CacheManager {

	public static <V extends ExpiringEntry> Cache<V> createCache(int capacity, long expireTime, long pollInterval, TimeUnit unit) {
		return createCache(capacity, expireTime, pollInterval, unit, StampedBoundLongMap::new);
	}

	public static <V extends ExpiringEntry> Cache<V> createCache(int capacity, long expireTime, long pollInterval, TimeUnit unit, IntFunction<LongMap<V>> mapFunc) {
		return createCache(capacity, expireTime, pollInterval, unit, mapFunc, entry -> true);
	}

	public static <V extends ExpiringEntry> Cache<V> createCache(int capacity, long expireTime, long pollInterval,
			TimeUnit unit, IntFunction<LongMap<V>> mapFunc, Predicate<? super V> canExpire) {
		return new Cache<>(capacity, expireTime, pollInterval, unit, mapFunc, canExpire);
	}
}
