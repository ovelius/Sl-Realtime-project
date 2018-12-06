package se.poochoo;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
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
  
  public static class StopPopularitySorter implements Comparable<StopPopularitySorter> {
    @Override
    public int hashCode() {
      final int prime = 31;
      int result = 1;
      result = prime * result + popularity;
      result = prime * result + (int) (sid ^ (sid >>> 32));
      return result;
    }
    @Override
    public boolean equals(Object obj) {
      if (this == obj)
        return true;
      if (obj == null)
        return false;
      if (getClass() != obj.getClass())
        return false;
      StopPopularitySorter other = (StopPopularitySorter) obj;
      if (popularity != other.popularity)
        return false;
      if (sid != other.sid)
        return false;
      return true;
    }
    public StopPopularitySorter(long sid, int popularity) {
      this.sid = sid;
      this.popularity = popularity;
    }
    public long sid;
    public int popularity;
    @Override
    public int compareTo(StopPopularitySorter other) {
      if (other instanceof StopPopularitySorter) {
        return ((StopPopularitySorter)other).popularity - popularity;
      }
      return 0;
    }
    public String toString() {
      return "SID: " + sid + " pop: " + popularity;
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

  private List<StopPopularitySorter> getTopStops(Map<Long, Integer> map, int count) {
    ArrayList<StopPopularitySorter> queue = new ArrayList<>();
    synchronized (map) {
      for (Map.Entry<Long, Integer> entry : map.entrySet()) {
        queue.add(new StopPopularitySorter(entry.getKey(), entry.getValue()));
        if (queue.size() >= count) {
          break;
        }
      }
    }
    Collections.sort(queue);
    return queue;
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
  
  private void decrementMap(long key, Map<Long, Integer> map, int count) {
    synchronized (map) {
      Integer i = map.get(key);
      if (i == null || i <= count) {
        i = 0;
      } else {
        i -= count;
      }
      map.put(key, i);
    }
  }

  public void reportPopularity(long sid) {
    incrementMap(sid, stopPopularity);
  }
  
  public void decrementPromotedPopularity(long sid, int count) {
    decrementMap(sid, promotedStopPopularity, count);
  }

  public void reportPromotedPopularity(long sid) {
    incrementMap(sid, promotedStopPopularity);
  }

  public List<StopPopularitySorter> getMostPromotedStopsMap(int limit) {
    return getTopStops(promotedStopPopularity, limit);
  }

  public List<StopPopularitySorter> getMostLoadedStopsMap(int limit) {
    return getTopStops(stopPopularity, limit);
  }
}
