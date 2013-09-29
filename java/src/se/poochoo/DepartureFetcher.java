package se.poochoo;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import se.locutus.SynchronousDataFetcher;
import se.locutus.db.PositionCache;
import se.locutus.db.PositionMapping;
import se.locutus.db.TrafficTypes.TrafficType;
import se.locutus.departuredata.Departures;
import se.locutus.departuredata.MetroDepartures;
import se.poochoo.proto.Messages.SmartResponse;
import se.poochoo.proto.Messages.StopScore;

public class DepartureFetcher {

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

  private StopDepartures forSingleStop(long sid) {
    PositionMapping mapping = PositionCache.getAndVerifyMapping(sid);
    MetroDepartures metroDepartures = null;
    Departures departures =
        SynchronousDataFetcher.getDepartureInstance().get(String.valueOf(sid));
    if (!mapping.isTrafficSet() || mapping.hasTrafficType(TrafficType.METRO)) {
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

  public Map<Long, StopDepartures> getDeparturesFor(List<PositionMappingRanking> stops,
      SmartResponse.Builder response) {
    HashMap<Long, StopDepartures> resultMap = new HashMap<Long, StopDepartures>();
    // TODO: Return early instead of loading all the data.
    for (PositionMappingRanking positionRanking : stops) {
      long sid = positionRanking.getPositionMapping().getSid();
      resultMap.put(sid, forSingleStop(sid));
      if (response != null) {
        setStopLoaded(sid, response);
      }
    }
    return resultMap;
  }
}
