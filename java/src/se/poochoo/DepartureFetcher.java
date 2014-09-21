package se.poochoo;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Future;

import se.locutus.GenericDataLoadingCache;
import se.locutus.departuredata.StopDepartureData;
import se.locutus.util.Debug;
import se.poochoo.VariableValues.Variable;
import se.poochoo.function.DepartureDataExpiredPredicate;
import se.poochoo.function.ExpiredPredicateWithSelectors;
import se.poochoo.proto.Messages.DataSelector;
import se.poochoo.proto.Messages.SmartResponse;
import se.poochoo.proto.Messages.StopScore;

import com.google.common.util.concurrent.Futures;
import com.google.inject.Inject;

public class DepartureFetcher {
  @Inject
  private GenericDataLoadingCache<Integer, StopDepartureData> dataCache;
  @Inject
  private DepartureDataExpiredPredicate departureDataExpired;
  @Inject
  private ExecutorService executorService; 

  private Future<StopDepartureData> forSingleStop(
      final Long sid,
      List<DataSelector> explicitSelectors) {
    final ExpiredPredicateWithSelectors cachePredicate =
        ExpiredPredicateWithSelectors.forDataSelectors(
            explicitSelectors, departureDataExpired);
    // Quickly check if it's there.
    StopDepartureData data = dataCache.getIfValid(sid.intValue(),  cachePredicate);
    // If it isn't maybe load data asynchronously.
    if (data == null
        && VariableValues.getEnabledState(Variable.USE_EXTRA_WORKER_THREAD)) {
      return executorService.submit(new Callable<StopDepartureData>() {
        @Override
        public StopDepartureData call() throws Exception {
          return dataCache.get(sid.intValue(), cachePredicate);
        }
      }); 
    } else {
      // Use the blocking method to get data.
      data = dataCache.get(sid.intValue(), cachePredicate);
    }
    return Futures.immediateFuture(data);
  }

  private void setStopLoaded(long sid, SmartResponse.Builder response) {
    for (int i = 0; i < response.getStopScoreCount(); i++) {
      StopScore.Builder stopScore = response.getStopScoreBuilder(i);
      if (stopScore.getSid() == sid) {
        stopScore.setLoaded(true);
      }
    }
  }

  private void loadStopData(
      List<RankedStop> stops,
      HashMap<Integer, Future<StopDepartureData>> resultMap,
      boolean searchQuery,
      List<DataSelector> explicitSelectors,
      SmartResponse.Builder response) {
    int maxStops = VariableValues.getCurrentScoreFor(Variable.MAX_STOPS_TO_LOAD);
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
      Long sid = positionRanking.getPositionMapping().getSid();
      if (response != null) {
        setStopLoaded(sid, response);
      }
      fetched++;
      Debug.printFormat(getClass(), "Grabbing departures for %s", sid);
      resultMap.put(sid.intValue(), forSingleStop(sid, explicitSelectors));
    }
  }

  public Map<Integer, Future<StopDepartureData>> getDeparturesFor(
      List<RankedStop> stops,
      boolean searchQuery,
      List<DataSelector> explicitSelectors,
      SmartResponse.Builder response) {
    HashMap<Integer, Future<StopDepartureData>> resultMap = new HashMap<>();
    loadStopData(stops, resultMap, searchQuery, explicitSelectors, response);
    Statistics.report(getClass(), "loadedStops", resultMap.size());
    return resultMap;
  }
}
