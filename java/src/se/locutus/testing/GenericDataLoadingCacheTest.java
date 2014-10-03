package se.locutus.testing;


import static org.junit.Assert.assertEquals;

import java.time.Clock;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.Test;

import se.locutus.GenericDataLoadingCache;

import com.google.common.base.Function;
import com.google.common.base.Predicates;
import com.google.common.base.Throwables;

public class GenericDataLoadingCacheTest {

  private class DelayFunction implements Function<String, Integer> {
    private final long delayMs;
    private final AtomicInteger called = new AtomicInteger();
    public DelayFunction(long delayMs) {
      this.delayMs = delayMs;
    }
    @Override
    public Integer apply(String input) {
      try {
        Thread.sleep(delayMs);
      } catch (InterruptedException e) {
        Throwables.propagate(e);
      }
      return called.incrementAndGet();
    }
  }

  private void assertGetWithNewThread(
      final GenericDataLoadingCache<String, Integer> cache,
      final String key,
      final Integer value) {
    new Thread() {
      @Override
      public void run() {
        assertEquals(
            value,
            cache.get(key, Predicates.<Integer>alwaysFalse()));
      }
    }.start();
  }

  @Test
  public void testCacheWithThreads() throws Exception {
    String key = "key";
    GenericDataLoadingCache<String, Integer> cache =
        new GenericDataLoadingCache<>(2000, 2500, new DelayFunction(500), Clock.systemDefaultZone());
    // First thread takes lock, gets 1 back.
    assertGetWithNewThread(cache, key, 1);
    Thread.sleep(200);
    // This thread gets 1 back after waiting 300ms.
    assertEquals(
        (Integer) 1,
        cache.get(key, Predicates.<Integer>alwaysFalse()));
  }
}
