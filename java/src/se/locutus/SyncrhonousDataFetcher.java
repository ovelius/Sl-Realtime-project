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

  private HashMap<String, Object >  locks = new HashMap<String, Object>();
  private HashMap<String, Departures > cache = new HashMap<String, Departures>();
  private HashMap<String, Long> lastUsed = new HashMap<String, Long>();
  private int requestCounter = 0;

  public void getMapJSON(HashMap<String, Object> map, String siteId, int index, boolean small, String tts) {
    MetroDepartures deps = (MetroDepartures)get(siteId, null, index);
    if( deps == null)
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

  public Departure getFirst(String siteId, String[] dep, boolean small, int minsec, String tts,HashMap<String, Object> map) {
    if( map == null)
      map = new HashMap<String,Object>();
    Departures deps = get(siteId, dep, -1);
    Departure departure = null;
    if( deps != null)
       departure  = deps.getJSON(dep,small, map, minsec,tts,false);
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


  public void getMapJSON(HashMap<String, Object> map,String siteId, String[] dep, boolean small, int minsec, String tts, boolean rtonly) {
    Departures deps = get(siteId, dep, -1);
    if( deps == null)
      Content.errorMessage(map,"Inga avgångar kunde laddas för hållplatsen(==null)");
    else
      deps.getJSON(dep,small, map, minsec,tts,rtonly);

    if( dep == null || dep.length== 0) {
      PositionMapping m = PositionCache.getAndVerifyMapping(Long.valueOf(siteId),null);
      m.addToMap(map);
    }
  }


  private Departures get(String siteId, String[] dep, int index) {
    Departures deps = cache.get(siteId);
    if( deps == null) {
      Stat.miss();
      return fetch(siteId, dep == null);
    } else if( (dep == null && ((MetroDepartures)deps).hasExpired(index) ) || (dep != null && deps.hasExpired(dep))) {
      Stat.miss();
      return fetch(siteId, dep == null);
    } else  {
      //Debug.print(getClass(), deps.toString());
      Stat.hit();
      return deps;
    }
  }

  public void lowMemory() {
    cache.clear();
  }


  private Departures fetch(String siteId, boolean metro) {

    Debug.print(SyncrhonousDataFetcher.class,"Getting lock...");
    Object o = locks.get(siteId);
    Debug.print(SyncrhonousDataFetcher.class,"..got lock.");
    if( o == null) {
      o = new Object();
      locks.put(siteId, o);

      Departures deps = null;
      try {
      if( metro )
        deps = new MetroDepartures( siteId );
      else 
        deps = new Departures( siteId );
      } catch(Exception e) {
        Debug.print(SyncrhonousDataFetcher.class,"Error fetching data:"+e.toString());
        e.printStackTrace();
      }
      requestCounter++;
      lastUsed.put(siteId, System.currentTimeMillis());
      cache.put(siteId, deps);
      Debug.print(SyncrhonousDataFetcher.class,"Waiting for monitor...");
      locks.remove(siteId);
      synchronized(o) {
        o.notifyAll();
      }
      Debug.print(SyncrhonousDataFetcher.class,"Finished.");
      return deps;
    } else {
      Stat.thread();
      synchronized(o) {
        try {
          o.wait(5000);
        } catch (InterruptedException e) {
          locks.remove(siteId); //self corrected
          return null;
        }
      }
      return cache.get(siteId);
    }
  }
}
