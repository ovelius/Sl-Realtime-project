package se.locutus.db;

import java.util.ArrayList;
import java.util.concurrent.ConcurrentHashMap;

import se.locutus.departuredata.StopSearchData.SingleStopData;

import com.google.common.base.Preconditions;
import com.google.inject.Inject;
import com.google.inject.Singleton;

@Singleton
public class PositionCache {
  private final ConcurrentHashMap<Long, PositionMapping> cache = new ConcurrentHashMap<Long, PositionMapping>();
  private final ConcurrentHashMap<String, Long> sidMapping = new ConcurrentHashMap<String,Long>();

  private final ConcurrentHashMap<String, ArrayList<PositionMapping>> searchCache = new ConcurrentHashMap<String,ArrayList<PositionMapping>>();
  private final ConcurrentHashMap<String, ArrayList<PositionMapping>> boxCache = new ConcurrentHashMap<String,ArrayList<PositionMapping>>();
  private final ConcurrentHashMap<String, Long> boxCacheTimeLong = new ConcurrentHashMap<String,Long>();

  public static final int BOX_CACHE_TIMEOUT = 120*60*1000;

  @Inject
  public PositionCache() {
    if (SQLWrapper.isEnabled()) {
      PositionMapping.createTable();
    }
  }

  public void put(long sid, PositionMapping mapping) {
    cache.put(sid, mapping);
    String name = mapping.getName();
    if (name.contains("(")) {
      name = name.substring(0, name.indexOf("(")).trim();
    }
    sidMapping.put(name, sid);
  }

  PositionMapping getMapping(long sid) {
    return getMapping( sid, null);
  }

  Long getSidForName(String name) {
    return sidMapping.get(name);
  }

  void putBoxSearch(String q, ArrayList<PositionMapping> result, long timeout) {
    boxCache.put(q, result);
    boxCacheTimeLong.put(q, timeout);
  }

  void putInSearchCache(String q, ArrayList<PositionMapping> result) {
    searchCache.put(q, result);
  }

  public boolean isLoadedInCache(long sid) {
    PositionMapping m = cache.get(sid);
    if (m == null) {
      m = new PositionMapping(sid);
    }
    return m.isInitialized();
  }

  public PositionMapping getMapping(Long sid, SingleStopData data) {
    PositionMapping m = cache.get(sid);
    if (m == null) {
      m = new PositionMapping(sid);
      if (!m.isInitialized()) {
        Preconditions.checkArgument(data != null,
            "Data is null for %s :/", sid);
        m = new PositionMapping(data);
        m.save();
      }
      cache.put(sid, m);
      sidMapping.put(m.getName(), sid);
    }
    return m;
  }
}
