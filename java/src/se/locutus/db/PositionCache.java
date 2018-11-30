package se.locutus.db;

import java.util.concurrent.TimeUnit;

import org.eclipse.jdt.annotation.Nullable;

import se.locutus.departuredata.StopSearchData.SingleStopData;
import se.poochoo.proto.Messages.SelectionDeviceData;

import com.google.common.base.Preconditions;
import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import com.google.common.cache.LoadingCache;
import com.google.common.collect.ImmutableSet;
import com.google.inject.Inject;
import com.google.inject.Singleton;

@Singleton
public class PositionCache {
  // The cache of sid -> PositionMapping.
  private final Cache<Long, PositionMapping> cache;
  // The cache for search queries, "T-Centralen" -> sid:s.
  private final LoadingCache<String, ImmutableSet<Long>> searchCache;
  // The cache for departure search queries, "178 M" -> sid:s.
  private final LoadingCache<String, ImmutableSet<Long>> searchByDepartureNameCache;
  // The cache for position -> sid:s.
  private final LoadingCache<SelectionDeviceData.Position, ImmutableSet<Long>> positionSearchCache;

  @Inject
  public PositionCache(
      StopByNameLoader stopByNameLoader,
      StopByDepartureNameLoader stopByDepartureNameLoader,
      StopByPositionLoader stopByPostionLoader) {
    cache = CacheBuilder.newBuilder()
        .expireAfterWrite(3, TimeUnit.DAYS)
        .build();
    searchCache = CacheBuilder.newBuilder()
        .expireAfterWrite(3, TimeUnit.DAYS)
        .build(stopByNameLoader);
    searchByDepartureNameCache = CacheBuilder.newBuilder()
        .expireAfterWrite(3, TimeUnit.DAYS)
        .build(stopByDepartureNameLoader);
    positionSearchCache = CacheBuilder.newBuilder()
        .expireAfterWrite(3, TimeUnit.DAYS)
        .build(stopByPostionLoader);

    if (SQLWrapper.isEnabled()) {
      PositionMapping.createTable();
    }
  }

  public void put(long sid, PositionMapping mapping) {
    cache.put(sid, mapping);
  }

  public void clear() {
    cache.invalidateAll();
    positionSearchCache.invalidateAll();
    searchByDepartureNameCache.invalidateAll();
  }
  
  public boolean isLoadedInCache(long sid) {
    return loadAndPutInCache(sid) != null;
  }

  public PositionMapping getMapping(Long sid) {
    return getMapping(sid, null);
  }

  public PositionMapping getMapping(Long sid, SingleStopData data) {
    PositionMapping m = loadAndPutInCache(sid);
    if (m == null) {
      Preconditions.checkArgument(data != null,
          "Data is null for %s :/", sid);
      m = new PositionMapping(data);
      m.save();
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
    return value;
  }

  public ImmutableSet<Long> getSearchByDepartureName(String q) {
    return searchByDepartureNameCache.getUnchecked(q); 
  }

  public ImmutableSet<Long> getSearchByName(String q) {
    return searchCache.getUnchecked(q);
  }

  public ImmutableSet<Long> getSearchByPostion(SelectionDeviceData.Position position) {
    return positionSearchCache.getUnchecked(position);
  }

  public Cache<Long, PositionMapping> getCache() {
    return cache;
  }
}
