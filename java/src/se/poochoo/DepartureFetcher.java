package se.poochoo;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.google.inject.Inject;

import se.locutus.SynchronousDataFetcher;
import se.locutus.db.PositionQuery;
import se.locutus.db.PositionMapping;
import se.locutus.db.StopDataDedup;
import se.locutus.db.TrafficTypes.TrafficType;
import se.locutus.departuredata.Departures;
import se.locutus.departuredata.MetroDepartures;
import se.locutus.util.Debug;
import se.locutus.util.ExceptionTracker;
import se.poochoo.VariableValues.Variable;
import se.poochoo.proto.Messages.DataSelector;
import se.poochoo.proto.Messages.SmartResponse;
import se.poochoo.proto.Messages.StopScore;

public class DepartureFetcher {

  @Inject
  public DepartureFetcher() { };

  public static class StopDepartures {
    private final Departures departures;
    private final MetroDepartures metroDepartures;
    public StopDepartures(Departures departures, MetroDepartures metroDepartures) {
      this.departures = departures;
      this.metroDepartures = metroDepartures;
    }
    public Departures getDepartures() {
      return departures;
    }
    public MetroDepartures getMetroDepartures() {
      return metroDepartures;
    }
    public String toString() {
      return departures + " : " + metroDepartures;
    }
  }

  private long changeToAlias(long sid, boolean metro) {
    if (StopDataDedup.getInstance().hasMapping(sid, metro)) {
      sid = StopDataDedup.getInstance().getMapping(sid, metro); 
    }
    return sid;
  }

  private boolean shouldLoadMetro(long sid, List<DataSelector> explicitSelectors) {
    for (DataSelector selector : explicitSelectors) {
      if (selector.getSid() == sid && selector.getMetro()) {
        return true;
      }
    }
    return explicitSelectors.size() == 0;
  }

  private StopDepartures forSingleStop(long sid, List<DataSelector> explicitSelectors) {
    PositionMapping mapping = PositionQuery.getAndVerifyMapping(sid);
    MetroDepartures metroDepartures = null;
    boolean loadMetro = shouldLoadMetro(sid, explicitSelectors); 
    Departures departures =
        SynchronousDataFetcher.getDepartureInstance().get(String.valueOf(sid), explicitSelectors);
    if (loadMetro && (!mapping.hasTrafficType(TrafficType.METRO_CHECKED) || mapping.hasTrafficType(TrafficType.METRO))) {
      Statistics.report("loadMetroForStop");
      metroDepartures = (MetroDepartures) SynchronousDataFetcher.getMetroInstance()
          .get(String.valueOf(sid));
    }
    return new StopDepartures(departures, metroDepartures);
  }

  private void setStopLoaded(long sid, SmartResponse.Builder response) {
    for (int i = 0; i < response.getStopScoreCount(); i++) {
      StopScore.Builder stopScore = response.getStopScoreBuilder(i);
      if (stopScore.getSid() == sid) {
        stopScore.setLoaded(true);
      }
    }
  }

  private Thread loadStopDataInNewThread(
      final HashMap<Long, StopDepartures> resultMap,
      final long sid, final List<DataSelector> explicitSelectors) {
    Thread thread = new Thread() {
      public void run() {
        resultMap.put(sid, forSingleStop(sid, explicitSelectors));
      }
    };
    thread.start();
    return thread;
  }

  private void loadStopData(
      List<RankedStop> stops,
      HashMap<Long, StopDepartures> resultMap,
      boolean searchQuery,
      List<DataSelector> explicitSelectors,
      SmartResponse.Builder response) {
    int maxStops = VariableValues.getCurrentScoreFor(Variable.MAX_STOPS_TO_LOAD);
    // TODO: Support more threads, make code nicer.
    Thread extraThread = null;

    int fetched = 0;
    for (int i = 0; i < stops.size(); i++) {
      RankedStop positionRanking = stops.get(i);
      if (fetched >= maxStops) {
        break;
      }
      // For some reason we should not load this stop.
      if (!positionRanking.shouldLoadDepartures()) {
        continue;
      }
      // User did a search but this stop doesn't seem to be relevant.
      if (searchQuery && !positionRanking.hasSearchMatches()) {
        continue;
      }
      long sid = positionRanking.getPositionMapping().getSid();
      if (response != null) {
        setStopLoaded(sid, response);
      }
      fetched++;
      Debug.printFormat(getClass(), "Grabbing departures for %s", sid);
      if (extraThread == null 
          && (i != stops.size() -1) // Don't create thread if last stop.
          && VariableValues.getEnabledState(Variable.USE_EXTRA_WORKER_THREAD)) {
        Debug.printFormat(getClass(), "Created extra worker thread");
        Statistics.report("workerThreadsCreated");
        extraThread = loadStopDataInNewThread(resultMap, sid, explicitSelectors);
      } else {
        resultMap.put(sid, forSingleStop(sid, explicitSelectors));
      }
    }
    if (extraThread != null) {
      try {
        extraThread.join();
      } catch (InterruptedException e) {
        ExceptionTracker.reportException(e);
        e.printStackTrace();
      }
    }
  }

  public Map<Long, StopDepartures> getDeparturesFor(
      List<RankedStop> stops,
      boolean searchQuery,
      List<DataSelector> explicitSelectors,
      SmartResponse.Builder response) {
    HashMap<Long, StopDepartures> resultMap = new HashMap<Long, StopDepartures>();

    loadStopData(stops, resultMap, searchQuery, explicitSelectors, response);

    Statistics.report("loadedStops", resultMap.size());
    return resultMap;
  }
}
