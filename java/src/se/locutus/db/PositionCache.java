package se.locutus.db;

import java.util.ArrayList;
import java.util.concurrent.TimeUnit;

import org.eclipse.jdt.annotation.Nullable;

import se.locutus.departuredata.StopSearchData.SingleStopData;

import com.google.common.base.Preconditions;
import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import com.google.inject.Inject;
import com.google.inject.Singleton;

@Singleton
public class PositionCache {
  private final Cache<Long, PositionMapping> cache;

  private final Cache<String, ArrayList<PositionMapping>> searchCache;
  private final Cache<String, ArrayList<PositionMapping>> boxCache;

  @Inject
  public PositionCache() {
    cache = CacheBuilder.newBuilder()
        .expireAfterAccess(3, TimeUnit.DAYS)
        .build();
    searchCache = CacheBuilder.newBuilder()
        .expireAfterAccess(3, TimeUnit.DAYS)
        .build();
    boxCache = CacheBuilder.newBuilder()
        .expireAfterWrite(3, TimeUnit.DAYS)
        .build();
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
  }

  PositionMapping getMapping(long sid) {
    return getMapping( sid, null);
  }

  void putBoxSearch(String q, ArrayList<PositionMapping> result) {
    boxCache.put(q, result);
  }

  void putInSearchCache(String q, ArrayList<PositionMapping> result) {
    searchCache.put(q, result);
  }

  public boolean isLoadedInCache(long sid) {
    return loadAndPutInCache(sid) != null;
  }

  public PositionMapping getMapping(Long sid, SingleStopData data) {
    PositionMapping m = cache.getIfPresent(sid);
    if (m == null) {
      m = new PositionMapping(sid);
      if (!m.isInitialized()) {
        Preconditions.checkArgument(data != null,
            "Data is null for %s :/", sid);
        m = new PositionMapping(data);
        m.save();
      }
      cache.put(sid, m);
    }
    return m;
  }

  @Nullable
  private PositionMapping loadAndPutInCache(Long sid) {
    PositionMapping value = cache.getIfPresent(sid);
    if (value == null) {
      PositionMapping m = new PositionMapping(sid);
      if (m.isInitialized()) {
        cache.put(sid, m);
        return m;
      }
    }
    return null;
  }
}
