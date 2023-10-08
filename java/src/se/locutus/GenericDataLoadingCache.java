package se.locutus;

import java.time.Clock;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;

import se.locutus.util.Debug;
import se.locutus.util.TimedDataSample;
import se.poochoo.Statistics;

import com.google.common.base.Function;
import com.google.common.base.Predicate;
import com.google.common.base.Stopwatch;
import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import com.google.inject.Singleton;
import static com.google.common.base.Preconditions.checkNotNull;

@Singleton
public class GenericDataLoadingCache<K, V> {

  private final long lockTimeMs;
  private final ConcurrentHashMap<K, Lock>  locks = new ConcurrentHashMap<K, Lock>();
  private final Cache<K, V> cache;
  private final Function<K, V> loader;
  private final TimedDataSample minuteSamples;

  public GenericDataLoadingCache(
      long lockTimeMs, long expireTimeMs, Function<K, V> loader, Clock clock) {
    this.lockTimeMs = lockTimeMs;
    this.loader = checkNotNull(loader);
    this.cache = CacheBuilder.newBuilder()
        .expireAfterWrite(expireTimeMs, TimeUnit.MILLISECONDS)
        .build();
    // Samples over one minute, 120 minutes in total.
    this.minuteSamples = new TimedDataSample(checkNotNull(clock), 120, 1000 * 60);
  }

  public V get(
      K key, Predicate<V> expiredPredicate) {
    Stopwatch watch = Stopwatch.createStarted();
    V cacheData = getIfValid(key, expiredPredicate);
    if (cacheData == null) {
      Statistics.report(getClass(), "CacheMiss");
      try {
        cacheData = lockAndLoad(key, expiredPredicate);
      } catch (InterruptedException e) {
        throw new RuntimeException(e);
      }
    } else {
      Statistics.report(getClass(), "CacheHit");
    }
    watch.stop();
    minuteSamples.collect(watch.elapsed(TimeUnit.MILLISECONDS));
    return cacheData;
  }

  /**
   * Grab the lock for the key and try filling the cache by calling the Function.
   */
  private V lockAndLoad(K key, Predicate<V> expiredPredicate) throws InterruptedException {
    Lock lock = locks.get(key);
    if (lock == null) {
      lock = new ReentrantLock();
      // Two calls on different threads might put two different lock objects here.
      locks.put(key, lock);
      Statistics.report(getClass(),"CacheCreatedLock");
      Debug.printFormat(getClass(), "Created lock for key %s", key);
    } else {
      Statistics.report(getClass(),"CacheUseExstingLock");
    }
    if (!lock.tryLock(lockTimeMs, TimeUnit.MILLISECONDS)) {
      Statistics.report(getClass(), "CacheLockTimeout");
      throw new InterruptedException(
          "Lock for " + key + " not acquired within " + lockTimeMs);
    }
    try {
      // Try again in case cached was filled while waiting for lock.
      V data = getIfValid(key, expiredPredicate);
      if (data == null) {
        data = loader.apply(key);
        cache.put(key, data);
      } else {
        Statistics.report(getClass(), "CacheFilledAfterLockWait");
      }
      return data;
    } finally {
      lock.unlock();
    }
  }

  /**
   * Try and grab a valid value from cache. Returns null if data in cache is invalid.
   */
  public V getIfValid(
      K key, Predicate<V> expiredPredicate) {
    V data = cache.getIfPresent(key);
    if (data != null && !expiredPredicate.apply(data)) {
      return data;
    }
    return null;
  }

  public void clear() {
    cache.invalidateAll();
  }

  public TimedDataSample getMinuteSamples() {
    return minuteSamples;
  }
}
