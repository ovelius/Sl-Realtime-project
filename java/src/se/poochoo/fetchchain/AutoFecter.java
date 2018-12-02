package se.poochoo.fetchchain;

import java.util.Map;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

import javax.inject.Singleton;

import com.google.inject.Inject;

import se.locutus.GenericDataLoadingCache;
import se.locutus.departuredata.StopDepartureData;
import se.poochoo.Statistics;
import se.poochoo.StopPopularity;
import se.poochoo.VariableValues;
import se.poochoo.VariableValues.Variable;

@Singleton
public final class AutoFecter implements Runnable {

  private final ScheduledExecutorService executor;
  private final StopPopularity stopPopularity;
  private final GenericDataLoadingCache<Integer, StopDepartureData> dataCache;
  
  @Inject
  public AutoFecter(ScheduledExecutorService executor, StopPopularity stopPopularity,
      GenericDataLoadingCache<Integer, StopDepartureData> dataCache) {
    this.executor = executor;
    this.stopPopularity = stopPopularity;
    this.dataCache = dataCache;
  }
  
  @Override 
  public void run() {
    Map<Integer, Long> popular = stopPopularity.getMostPromotedStopsMap(VariableValues.getCurrentScoreFor(Variable.AUTO_FETCH_STOPS));

    Statistics.report(getClass(), "AutoFetcherRunning");
    Statistics.report(getClass(), "WantToLoadStop", popular.size());
    // TODO: Implement.
    
    executor.schedule(this, 
        VariableValues.getCurrentScoreFor(Variable.AUTO_FETCH_STOPS_EVERY), TimeUnit.SECONDS);
  }

}
