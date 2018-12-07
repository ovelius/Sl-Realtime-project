package se.poochoo;

import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import se.locutus.util.Debug;
import se.poochoo.proto.Messages.SmartRequestHeader;

import com.google.common.collect.ImmutableMap;
import com.google.common.collect.ImmutableSet;
import com.google.common.collect.Maps;

public class Statistics {

  public static final String KEY_SEPARATOR = "$";
  public static Map<String, AtomicInteger> API_VERSION_STATS = Maps.newConcurrentMap();
  public static Map<String, AtomicInteger> GENERIC_STATS = Maps.newConcurrentMap();

  public static void reportApi(SmartRequestHeader header) {
    String key = new StringBuilder()
        .append(header.getClientId())
        .append("_")
        .append(header.getApi())
        .toString();
    incrementApi(key);
  }
  
  public static void reportNgApi(int api) {
    incrementApi("NG_" + api);
  }
  
  public static void reportLegacyApi(int api) {
    incrementApi("legacy_" + api);
  }
  
  private static void incrementApi(String key) {
    AtomicInteger i = API_VERSION_STATS.get(key);
    if (i == null) {
      i = new AtomicInteger();
      API_VERSION_STATS.put(key, i);
    }
    i.addAndGet(1);
  }

  public static void report(Class<?> klass, String key) {
    report(klass, key, 1);
  }

  public static void report(Class<?> klass, String key, int count) {
    report(
        new StringBuilder()
            .append(klass.getName())
            .append(KEY_SEPARATOR)
            .append(key)
            .toString(),
        count);
  }

  private static void report(String key, int count) {
    if (count <= 0) {
      return;
    }
    AtomicInteger i = GENERIC_STATS.get(key);
    if (i == null) {
      i = new AtomicInteger();
      GENERIC_STATS.put(key, i);
    }
    i.addAndGet(count);
    if (Debug.isOn()) {
      Debug.printFormat(Statistics.class, "%s:%s (+%s)", key, i, count);
    }
  }

  public static int get(Class<?> klass, String key) {
    key = new StringBuilder()
        .append(klass.getName())
        .append(KEY_SEPARATOR)
        .append(key)
        .toString();
    AtomicInteger i = GENERIC_STATS.get(key);
    return i == null ? 0 : i.get();
  }

  public static int get(String key) {
    AtomicInteger i = GENERIC_STATS.get(key);
    return i == null ? 0 : i.get();
  }

  public static double ratio(
      Class<?> klass,
      String key1,
      String key2) {
    return ratio(
        new StringBuilder()
            .append(klass.getName())
            .append(KEY_SEPARATOR)
            .append(key1)
            .toString(),
        new StringBuilder()
            .append(klass.getName())
            .append(KEY_SEPARATOR)
            .append(key2)
            .toString());
  }

  public static double ratio(String key1, String key2) {
    double value1 = get(key1);
    double value2 = Math.max(get(key2), 1); // No division by zero.
    return value1 / value2;
  }


  public static Map<String, Integer> getAllForClass(Class<?> klass) {
    String name = klass.getName() + KEY_SEPARATOR;
    Map<String, Integer> map = Maps.newTreeMap();
    for (Map.Entry<String, AtomicInteger> entry : GENERIC_STATS.entrySet()) {
      if (entry.getKey().startsWith(name)) {
        map.put(entry.getKey(), entry.getValue().get());
      }
    }
    return map;
  }

  public static Map<String, Map<String, Integer>> getAll() throws ClassNotFoundException {
    ImmutableMap.Builder<String, Map<String, Integer>> builder = ImmutableMap.builder();
    for (String key : getClassKeys()) {
      Class<?> klass = Class.forName(key);
      builder.put(key,  getAllForClass(klass));
    }
    return builder.build();
  }

  public static ImmutableSet<String> getClassKeys() {
    ImmutableSet.Builder<String> builder = ImmutableSet.builder();
    for (Map.Entry<String, AtomicInteger> entry : GENERIC_STATS.entrySet()) {
      if (entry.getKey().contains(KEY_SEPARATOR)) {
        builder.add(entry.getKey().split("\\$")[0]);
      }
    }
    return builder.build();
  }
}
