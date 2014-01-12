package se.locutus.db;

import java.util.Map;

import com.google.common.collect.ImmutableMap;
import com.google.common.collect.Maps;

import se.locutus.util.Debug;
import se.locutus.util.ExceptionTracker;

/**
 * A class used for mapping stop to each other.
 * E.g. if we try to fetch data for 1002, fetching for 9020 might return
 * exactly the same data.
 *
 */
public class StopDataDedup {

  private static final String STOP_DATA_KEY_PREFIX = "_StopDataDedup";

  private static StopDataDedup instance;

  public static StopDataDedup getInstance() {
    if (instance == null) {
      instance = new StopDataDedup();
    }
    return instance;
  }

  private Map<String, Long> stopToStopMapping = Maps.newHashMap();

  public StopDataDedup() {
    try {
      loadAll();
    } catch (Exception e) {
      ExceptionTracker.reportException(e);
      e.printStackTrace();
    }
  }

  private String buildKey(long sid, boolean metro) {
    return metro ? sid + "_m" : String.valueOf(sid);
  }

  private void loadAll() {
    if (!SQLWrapper.isEnabled()) {
      return;
    }
    Map<String, String> allSettings = KeyValueStorage.getInstance().getAll(STOP_DATA_KEY_PREFIX);
    for (Map.Entry<String, String> entry : allSettings.entrySet()) {
      String key = entry.getKey();
      if ("".equals(entry.getValue())) {
        Debug.printFormat(getClass(), "Dropping empty value for key '%s'", key);
        continue;
      }
      Debug.printFormat(getClass(), "Put '%s' -> '%s'", key, entry.getValue());
    }
  }

  public Map<String, Long> getAll() {
    return ImmutableMap.copyOf(stopToStopMapping);
  }

  public boolean hasMapping(long sid, boolean metro) {
    return stopToStopMapping.containsKey(buildKey(sid, metro));
  }

  public Long getMapping(long sid, boolean metro) {
    return stopToStopMapping.get(buildKey(sid, metro));
  }

  public void remove(long sid, boolean metro) {
    String key = buildKey(sid, metro);
    stopToStopMapping.remove(key);
    KeyValueStorage.getInstance().deleteFromDatabase(STOP_DATA_KEY_PREFIX + key);
  }

  public void add(long sid, boolean metro, long toStop) {
    String key = buildKey(sid, metro);
    stopToStopMapping.put(key, toStop);
    KeyValueStorage.getInstance().storeInDatabase(STOP_DATA_KEY_PREFIX + key, String.valueOf(toStop));
  }
}
