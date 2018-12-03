package se.poochoo;

import java.util.Map;
import java.util.PriorityQueue;
import java.util.TreeMap;

import javax.inject.Inject;
import javax.inject.Singleton;

import com.google.common.collect.Maps;

@Singleton
public class StopPopularity {
  
  @Inject
  public StopPopularity() {
    instance = this;
  }
  
  private static class StopPopularitySorter implements Comparable<StopPopularitySorter> {
    public StopPopularitySorter(long sid, int popularity) {
      this.sid = sid;
      this.popularity = popularity;
    }
    long sid;
    int popularity;
    @Override
    public int compareTo(StopPopularitySorter other) {
      if (other instanceof StopPopularitySorter) {
        return ((StopPopularitySorter)other).popularity - popularity;
      }
      return 0;
    }
  }

  private static StopPopularity instance;

  public static StopPopularity getInstance() {
    if (instance == null) {
      instance = new StopPopularity();
    }
    return instance;
  }

  private Map<Long, Integer> stopPopularity = Maps.newHashMap();
  private Map<Long, Integer> promotedStopPopularity = Maps.newHashMap();

  private TreeMap<Integer, Long> getTopStops(Map<Long, Integer> map, int count) {
    TreeMap<Integer, Long> result = Maps.newTreeMap();
    PriorityQueue<StopPopularitySorter> queue = new PriorityQueue<StopPopularitySorter>();
    synchronized (map) {
      for (Map.Entry<Long, Integer> entry : map.entrySet()) {
        queue.add(new StopPopularitySorter(entry.getKey(), entry.getValue()));
      }
    }
    for (StopPopularitySorter entry : queue) {
      result.put(entry.popularity, entry.sid);
      if (result.size() >= count) {
        break;
      }
    }
    return result;
  }

  private void incrementMap(long key, Map<Long, Integer> map) {
    synchronized (map) {
      Integer i = map.get(key);
      if (i == null) {
        i = 0;
      }
      map.put(key, i + 1);
    }
  }

  public void reportPopularity(long sid) {
    incrementMap(sid, stopPopularity);
  }

  public void reportPromotedPopularity(long sid) {
    incrementMap(sid, promotedStopPopularity);
  }

  public TreeMap<Integer, Long> getMostPromotedStopsMap(int limit) {
    return getTopStops(promotedStopPopularity, limit);
  }

  public TreeMap<Integer, Long> getMostLoadedStopsMap(int limit) {
    return getTopStops(stopPopularity, limit);
  }
}
