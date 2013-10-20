package se.poochoo.testing;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.TreeMap;

import org.junit.Test;

import com.google.common.collect.ImmutableMap;

import se.poochoo.StopPopularity;

public class StopPopularityTest {

  private StopPopularity stopPopularity = new StopPopularity();

  @Test
  public void testPopularity() throws InterruptedException {
    stopPopularity.reportPopularity(100);
    stopPopularity.reportPopularity(100);
    stopPopularity.reportPopularity(101);

    assertEquals(ImmutableMap.of(2, 100L), stopPopularity.getMostLoadedStopsMap(1));

    TreeMap<Integer, Long> map = stopPopularity.getMostLoadedStopsMap(100);
    int min = Integer.MAX_VALUE;
    for (int key : map.descendingKeySet()) {
      assertTrue(key < min);
      min = Math.min(key, min);
    }

    Thread t = new Thread() {
      public void run() {
        for (int i = 0; i < 10000; i++) {
          stopPopularity.reportPromotedPopularity(211);
        }
      }
    };
    t.start();

    for (int i = 0; i < 9999; i++) {
      stopPopularity.reportPromotedPopularity(233);
    }

    t.join();

    assertEquals(ImmutableMap.of(10000, 211L), stopPopularity.getMostPromotedStopsMap(1));
    assertEquals(ImmutableMap.of(10000, 211L, 9999, 233L),
        stopPopularity.getMostPromotedStopsMap(2));
  }

}
