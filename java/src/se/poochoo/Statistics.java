package se.poochoo;

import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import com.google.common.collect.Maps;

public class Statistics {

  public static Map<Integer, AtomicInteger> API_VERSION_STATS = Maps.newHashMap();
  public static Map<String, AtomicInteger> GENERIC_STATS = Maps.newHashMap();

  public static void reportApi(int api) {
    AtomicInteger i = API_VERSION_STATS.get(api);
    if (i == null) {
      i = new AtomicInteger();
      API_VERSION_STATS.put(api, i);
    }
    i.addAndGet(1);
  }

  public static void report(String key) {
    report(key, 1);
  }

  public static void report(String key, int count) {
    AtomicInteger i = GENERIC_STATS.get(key);
    if (i == null) {
      i = new AtomicInteger();
      GENERIC_STATS.put(key, i);
    }
    i.addAndGet(count);
  }

}
