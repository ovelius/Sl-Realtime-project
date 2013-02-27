package se.locutus;

import java.util.HashMap;
import java.util.Map;

import se.locutus.db.PositionCache;
import se.locutus.db.PositionMapping;
import se.locutus.departuredata.Departure;
import se.locutus.departuredata.Departures;
import se.locutus.departuredata.MetroDeparture;
import se.locutus.departuredata.MetroDepartures;
import se.locutus.util.Content;
import se.locutus.util.Debug;
import se.locutus.util.Stat;

public class SyncrhonousDataFetcher {

  private HashMap<String, Object>  locks = new HashMap<String, Object>();
  private HashMap<String, Departures> cache = new HashMap<String, Departures>();
  private int requestCounter = 0;
  private boolean metro = false;

  public SyncrhonousDataFetcher(boolean metro) {
    this.metro = metro;
  }

  public void getMetroJSON(HashMap<String, Object> map, String siteId,
                         int index, boolean small, String tts) {
    MetroDepartures deps = (MetroDepartures)get(siteId, index);
    if (deps == null)
      Content.errorMessage(map,"Inga avgångar för tunnelbanan kunde laddas (==null)");
    else
      deps.getJSON(index, small, map, tts);

    if( index == -1) {
      PositionMapping m = PositionCache.getAndVerifyMapping(Long.valueOf(siteId),null);
      m.addToMap(map);
    }
  }

  public void getStatistics(Map<String, String> map) {
    map.put("CachedData",""+cache.size());
    map.put("LockedStops",""+locks.size());
    map.put("RequestCount", String.valueOf(requestCounter));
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
        md.putLine1(map, deps.getCreateTime(), System.currentTimeMillis(), false, 0, tts);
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
          "Inga avgångar kunde laddas för hållplatsen(==null)");
    else
      deps.getAllDeparturesJSON(map, realtimeOnly);

    PositionMapping m = PositionCache.getAndVerifyMapping(
        Long.valueOf(siteId));
    m.addToMap(map);
  }

  public void getDeparturesMap(HashMap<String, Object> map, String siteId,
      String[] dep, boolean small, int minsec, String tts) {
    Departures deps = get(siteId, dep);
    if (deps == null)
      Content.errorMessage(map,
          "Inga avgångar kunde laddas för hållplatsen(==null)");
    else
      deps.getJSON(dep,small, map, minsec, tts);

    if (dep == null || dep.length== 0) {
      PositionMapping m =
          PositionCache.getAndVerifyMapping(Long.valueOf(siteId));
      m.addToMap(map);
    }
  }

  private Departures get(String siteId) {
    return get(siteId, null, -1);
  }
  private Departures get(String siteId, String[] dep) {
    return get(siteId, dep, -1);
  }
  private Departures get(String siteId, int index) {
    return get(siteId, null, index);
  }
  private Departures get(String siteId, String[] dep, int index) {
    Departures deps = cache.get(siteId);
    if (deps == null) {
      Stat.miss();
      return fetch(siteId);
    } else if (metro && ((MetroDepartures)deps).hasExpired(index) ||
              (!metro && deps.hasExpired(dep))) {
      Stat.miss();
      return fetch(siteId);
    } else {
      Stat.hit();
      return deps;
    }
  }

  public void lowMemory() {
    cache.clear();
  }

  private Departures evaluateCacheInformation(String siteID, 
                                              Departures newDep) {
    // Special handling of situation where no data is received.
    // In this case we try to keep the data in cache.
    Departures inCache = cache.get(siteID);
    /*if (!metro && inCache != null && inCache.getDepartures().size() > 1 && 
        newDep.getDepartures().size() == 0) {
      int cacheCount = inCache.getDepartures().size();
      if (!inCache.getDepartures().get(cacheCount - 1)
          .hasExpired(System.currentTimeMillis())) {
        Debug.print(SyncrhonousDataFetcher.class,
            "Did not replace content in cache.");
        return inCache;
      }
    }*/
    return newDep;
  }

  private Departures fetch(String siteId) {
    Debug.print(SyncrhonousDataFetcher.class, "Getting lock...");
    Object o = locks.get(siteId);
    if (o == null) {
      o = new Object();
      locks.put(siteId, o);

      Departures deps = null;
      try {
        if (metro)
          deps = new MetroDepartures(siteId);
        else 
          deps = new Departures(siteId);
      } catch(Exception e) {
        Debug.print(SyncrhonousDataFetcher.class,
            "Error fetching data:"+e.toString());
        e.printStackTrace();
      }
      requestCounter++;

      // See if the information in cache i better than
      // the information that we got.
      deps = evaluateCacheInformation(siteId, deps);

      cache.put(siteId, deps);
      locks.remove(siteId);

      synchronized(o) {
        o.notifyAll();
      }
      Debug.print(SyncrhonousDataFetcher.class, "Finished.");
      return deps;
    } else {
      Stat.thread();
      synchronized(o) {
        try {
          o.wait(5000);
        } catch (InterruptedException e) {
          return null;
        }
      }
      locks.remove(siteId); // Make sure lock is not persisted.
      return cache.get(siteId);
    }
  }
}
