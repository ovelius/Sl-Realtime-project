package se.poochoo.fetchchain;

import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

import javax.inject.Singleton;

import com.google.common.base.Predicates;
import com.google.common.base.Stopwatch;
import com.google.inject.Inject;

import se.locutus.GenericDataLoadingCache;
import se.locutus.departuredata.StopDepartureData;
import se.poochoo.Statistics;
import se.poochoo.StopPopularity;
import se.poochoo.StopPopularity.StopPopularitySorter;
import se.poochoo.VariableValues;
import se.poochoo.VariableValues.Variable;

@Singleton
public final class AutoFetcher implements Runnable {

  private final ScheduledExecutorService executor;
  private final StopPopularity stopPopularity;
  private final GenericDataLoadingCache<Integer, StopDepartureData> dataCache;
  
  @Inject
  public AutoFetcher(ScheduledExecutorService executor, StopPopularity stopPopularity,
      GenericDataLoadingCache<Integer, StopDepartureData> dataCache) {
    this.executor = executor;
    this.stopPopularity = stopPopularity;
    this.dataCache = dataCache;
  }
  
  @Override 
  public void run() {
    List<StopPopularitySorter> popular = stopPopularity.getMostPromotedStopsMap(VariableValues.getCurrentScoreFor(Variable.AUTO_FETCH_STOPS));

    Statistics.report(getClass(), "AutoFetcherRunning");
    Stopwatch watch = Stopwatch.createStarted();
     
    for (StopPopularitySorter stop : popular) {
      if (stop.popularity == 0) {
        Statistics.report(getClass(), "SkippingStopTooOld");        
        continue;
      }
      Statistics.report(getClass(), "WantToLoadStop");
      try {
        // Decrement by 2 so demote this stop.
        stopPopularity.decrementPromotedPopularity(stop.sid, 2);
        dataCache.get((int)stop.sid, Predicates.<StopDepartureData>alwaysTrue());
        Statistics.report(getClass(), "LoadedStop");
      } catch (Exception e) {
        Statistics.report(getClass(), "FailedToLoadStop");
      }
    }
    int scheduleSeconds = VariableValues.getCurrentScoreFor(Variable.AUTO_FETCH_STOPS_EVERY);
    watch.stop();
    if (watch.elapsed(TimeUnit.SECONDS) > scheduleSeconds) {
      Statistics.report(getClass(), "AutoFetcherOverrun_" + popular.size());
      scheduleSeconds = 1;
    } else {
      Statistics.report(getClass(), "AutoFetcherOnTime");
      scheduleSeconds -= watch.elapsed(TimeUnit.SECONDS);
    }
    executor.schedule(this, scheduleSeconds, TimeUnit.SECONDS);
  }

}
