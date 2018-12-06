package se.poochoo.testing;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.List;

import org.junit.Test;

import com.google.common.collect.ImmutableList;

import se.poochoo.StopPopularity;
import se.poochoo.StopPopularity.StopPopularitySorter;

public class StopPopularityTest {

  private StopPopularity stopPopularity = new StopPopularity();

  @Test
  public void testPopularity() throws InterruptedException {
    stopPopularity.reportPopularity(100);
    stopPopularity.reportPopularity(100);
    stopPopularity.reportPopularity(101);

    assertEquals(ImmutableList.of(new StopPopularitySorter(100L, 2)),
        stopPopularity.getMostLoadedStopsMap(1));

    List<StopPopularitySorter> stops = stopPopularity.getMostLoadedStopsMap(100);
    int min = Integer.MAX_VALUE;
    for (StopPopularitySorter stop : stops) {
      assertTrue(stop.popularity < min);
      min = Math.min(stop.popularity, min);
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

    assertEquals(ImmutableList.of(new StopPopularitySorter(211L, 10000)),
        stopPopularity.getMostPromotedStopsMap(1));
    assertEquals(ImmutableList.of(new StopPopularitySorter(211L, 10000),
        new StopPopularitySorter(233L, 9999)),
        stopPopularity.getMostPromotedStopsMap(2));
    stopPopularity.decrementPromotedPopularity(233L, 1);
    assertEquals(ImmutableList.of(new StopPopularitySorter(211L, 10000),
        new StopPopularitySorter(233L, 9998)),
        stopPopularity.getMostPromotedStopsMap(2));
    stopPopularity.decrementPromotedPopularity(211L, 3);
    assertEquals(ImmutableList.of(
        new StopPopularitySorter(233L, 9998),
        new StopPopularitySorter(211L, 9997)), 
        stopPopularity.getMostPromotedStopsMap(2));
    stopPopularity.decrementPromotedPopularity(211L, 9999);
    assertEquals(ImmutableList.of(
        new StopPopularitySorter(233L, 9998),
        new StopPopularitySorter(211L, 0)), 
        stopPopularity.getMostPromotedStopsMap(2));
  }

}
