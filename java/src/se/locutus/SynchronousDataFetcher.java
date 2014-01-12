package se.locutus;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import se.locutus.db.PositionMapping;
import se.locutus.db.PositionQuery;
import se.locutus.db.StopDataDedup;
import se.locutus.departuredata.Departure;
import se.locutus.departuredata.Departures;
import se.locutus.departuredata.DeparturesJSON;
import se.locutus.departuredata.MetroDeparture;
import se.locutus.departuredata.MetroDepartures;
import se.locutus.departuredata.MetroDeparturesJSON;
import se.locutus.util.Clock;
import se.locutus.util.Content;
import se.locutus.util.ExceptionTracker;
import se.locutus.util.Stat;
import se.poochoo.Statistics;
import se.poochoo.VariableValues;
import se.poochoo.VariableValues.Variable;
import se.poochoo.proto.Messages.DataSelector;

public class SynchronousDataFetcher {
  private static int OVERFLOW = 50;
  private static int loaded = 0;
  private static int failed = 0;
  private static double failureRate = -1.0;
  // Singleton instances.
  private static SynchronousDataFetcher departureFetcher = new SynchronousDataFetcher(false);
  private static SynchronousDataFetcher metroFetcher = new SynchronousDataFetcher(true);

  public static double getFailureRate() {
    return failureRate;
  }

  public static SynchronousDataFetcher getDepartureInstance() {
    return departureFetcher;
  }

  public static SynchronousDataFetcher getMetroInstance() {
    return metroFetcher;
  }

  private ConcurrentHashMap<Long, Object>  locks = new ConcurrentHashMap<Long, Object>();
  private ConcurrentHashMap<Long, Departures> cache = new ConcurrentHashMap<Long, Departures>();
  private boolean metro = false;

  private SynchronousDataFetcher(boolean metro) { 
    this.metro = metro;
  }

  private long maybeTranslateToOtherSid(String siteId) {
    long sid = Long.valueOf(siteId);
    if (StopDataDedup.getInstance().hasMapping(sid, metro)) {
      Statistics.report("changedLoadedStopDueToAlias");
      sid = StopDataDedup.getInstance().getMapping(sid, metro);
    }
    return sid;
  }

  public void getMetroJSON(HashMap<String, Object> map, String siteId,
                         int index, boolean small, String tts) {
    MetroDepartures deps = (MetroDepartures)getSubwayDeparture(siteId, index);
    if (deps == null)
      Content.errorMessage(map,"Inga avgångar för tunnelbanan kunde laddas (==null)");
    else
      deps.getJSON(index, small, map, tts);

    if( index == -1) {
      PositionMapping m = PositionQuery.getAndVerifyMapping(Long.valueOf(siteId),null);
      m.addToMap(map);
    }
  }

  public void getStatistics(Map<String, String> map) {
    map.put("CachedData",""+cache.size());
    map.put("LockedStops",""+locks.size());
  }

  public Departure getFirst(String siteId, String[] dep,
      boolean small, int minsec, String tts, HashMap<String, Object> map) {
    if (map == null)
      map = new HashMap<String,Object>();
    Departures deps = get(siteId, dep, -1);
    Departure departure = null;
    if( deps != null)
       departure  = deps.getJSON(dep, small, map, minsec, tts);
    return departure;
  }

  public MetroDeparture getMatchingMetro(String siteId, String name,
      HashMap<String,Object> map, String tts) {
    MetroDepartures deps = (MetroDepartures)get(siteId, null, 0);

    for (Departure d : deps.getDepartures()) {
      MetroDeparture md = (MetroDeparture)d;
      if( md.getDisplayRow1().contains(name)) {
        md.putLine1(map, deps.getCreateTime(), Clock.currentTimeMillis(), false, 0, tts);
        return md;
      }
    }
    map.put("notraffic", "true");
    return null;
  }

  public void getAllDeparturesJSON(HashMap<String, Object> map, String siteId,
      boolean realtimeOnly) {
    Departures deps = get(siteId);
    if (deps == null)
      Content.errorMessage(map,
          "Inga avg�ngar kunde laddas för hållplatsen(==null)");
    else
      deps.getAllDeparturesJSON(map, realtimeOnly);

    PositionMapping m = PositionQuery.getAndVerifyMapping(
        Long.valueOf(siteId));
    m.addToMap(map);
  }

  public void getDeparturesMap(HashMap<String, Object> map, String siteId,
      String[] dep, boolean small, int minsec, String tts) {
    Departures deps = getDepartures(siteId, dep);
    if (deps == null)
      Content.errorMessage(map,
          "Inga avgångar kunde laddas för hållplatsen(==null)");
    else
      deps.getJSON(dep,small, map, minsec, tts);

    if (dep == null || dep.length== 0) {
      PositionMapping m = PositionQuery.getAndVerifyMapping(Long.valueOf(siteId));
      m.addToMap(map);
    }
  }

  public Departures get(String siteId) {
    return get(siteId, null, -1);
  }
  private Departures getDepartures(String siteId, String[] dep) {
    return get(siteId, dep, -1);
  }
  private Departures getSubwayDeparture(String siteId, int index) {
    return get(siteId, null, index);
  }
  private Departures get(String oldSiteId, String[] dep, int index) {
    long sid = maybeTranslateToOtherSid(oldSiteId);
    Departures deps = cache.get(sid);
    if (deps == null) {
      Statistics.report("departureCacheMissLoadNew");
      Stat.miss();
      return fetchFromRemoteServer(sid);
    } else if (metro && ((MetroDepartures)deps).hasExpired(index) ||
              (!metro && deps.hasExpired(dep))) {
      Statistics.report("departureCacheMiss");
      Stat.miss();
      return fetchFromRemoteServer(sid);
    } else {
      Statistics.report("departureCacheHit");
      Stat.hit();
      return deps;
    }
  }

  public Departures get(String siteId, List<DataSelector> selectors) {
    long sid = maybeTranslateToOtherSid(siteId);
    Departures deps = cache.get(sid);
    if (deps == null) {
      Statistics.report("departureCacheMissLoadNew");
      Stat.miss();
      return fetchFromRemoteServer(sid);
    } else if (deps.hasExpired(selectors)) {
      Statistics.report("departureCacheMiss");
      Stat.miss();
      return fetchFromRemoteServer(sid);
    } else {
      Statistics.report("departureCacheHit");
      Stat.hit();
      return deps;
    }
  }

  public void lowMemory() {
    cache.clear();
  }

  private void count(boolean fail) {
    if (loaded >= OVERFLOW) {
      failureRate = (100*failed) / (loaded*1.0);
      loaded = 0;
      failed = 0;
      OVERFLOW = VariableValues.getCurrentScoreFor(Variable.OVERFLOW_REQUEST_FAILURE_RATIO);
    }
    loaded++;
    if (fail) {
      failed++;
    }
  }

  private static final int MIN_RECYCLE_MINUTES = 2;
  private static final int MAX_RECYCLE_TIME_MS = 3 * 60 * 1000;

  private void maybeTransferMetroDepartures(MetroDepartures oldDepartures, MetroDepartures newDepartures) {
    if (!VariableValues.getEnabledState(Variable.USE_RECYCLED_METRO_DEPARTURES)) {
      return;
    }
    if (oldDepartures != null) {
      if (oldDepartures.getDepartures().size() == newDepartures.getDepartures().size()) {
        int size = oldDepartures.getDepartures().size();
        for (int i = 0; i < size; i++) {
          MetroDeparture oldM = (MetroDeparture) oldDepartures.getDepartures().get(i);
          MetroDeparture newM = (MetroDeparture) newDepartures.getDepartures().get(i);
          if (!newM.hasLine2Minutes() && oldM.hasLine2Minutes()) {
            if (oldM.minLine2Minutes() > MIN_RECYCLE_MINUTES) {
              long time = 0;
              if (oldM.hasLine2CreateTime()) {
                time = oldM.getLine2CreateTime();
              } else {
                time = oldDepartures.getCreateTime();
              }
              if (Clock.currentTimeMillis() - time < MAX_RECYCLE_TIME_MS) {
                newM.setLine2CreateTime(time);
                newM.copyLine2From(oldM);
                Statistics.report("recycledMetroDeparture");
              }
            }
          }
        }
      }
    }
  }

  private Departures createDepartures(long sid) {
    boolean useJSON = VariableValues.getEnabledState(Variable.USE_JSON_DEPARTURES);
    try {
      if (metro) {
        MetroDepartures departures = null;
        if (useJSON) {
          departures = new MetroDeparturesJSON(sid);
        } else {
          departures = new MetroDepartures(sid);
        }
        maybeTransferMetroDepartures((MetroDepartures) cache.get(sid), departures);
        return departures;
      } else if (useJSON) {
        return new DeparturesJSON(sid);
      } else {
        return new Departures(sid);
      }
    } catch (Exception e) {
      ExceptionTracker.reportException(e);
      Statistics.report("failedDepartureFetch");
    }
    return null;
  }

  private Departures fetchFromRemoteServer(long sid) {
    Object siteLock = locks.get(sid);
    if (siteLock == null) {
      siteLock = new Object();
      locks.put(sid, siteLock);

      Departures deps = createDepartures(sid);

      count(deps == null);
      if (deps != null) {
        Statistics.report("successfulDepartureFetch");
        cache.put(sid, deps);
      }

      locks.remove(sid);

      synchronized(siteLock) {
        siteLock.notifyAll();
      }
      return deps;
    } else {
      Stat.thread();
      synchronized(siteLock) {
        try {
          siteLock.wait(5000);
        } catch (InterruptedException e) {
          return null;
        }
      }
      locks.remove(sid); // Make sure lock is not persisted.
      return cache.get(sid);
    }
  }
}
