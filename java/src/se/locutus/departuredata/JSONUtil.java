package se.locutus.departuredata;

import java.util.List;
import java.util.Map;

import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableMap;
import com.google.gson.Gson;

public class JSONUtil {

  @SuppressWarnings("unchecked")
  public static Map<String, Object> mapFromKey(Map<String, Object> map, String key) {
    Object object = map.get(key);
    if (object != null) {
      return (Map<String, Object>) object;
    }
    return ImmutableMap.of();
  }

  @SuppressWarnings("unchecked")
  public static List<Object> listFromKey(Map<String, Object> map, String key) {
    Object object = map.get(key);
    if (object != null) {
      try {
        return (List<Object>) object;
      } catch (ClassCastException e) {
        System.err.println("Couldn't cast " + object.getClass() + " \n" + object.toString());
      }
    }
    return ImmutableList.of();
  }

  @SuppressWarnings("unchecked")
  public static Map<String, Object> mapFromJSON(String data) {
    return new Gson().fromJson(data, Map.class);
  }
}
