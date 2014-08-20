package se.locutus.departuredata;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import com.google.common.base.Strings;
import com.google.common.collect.ImmutableList;

public class JSONUtils {

  public static ImmutableList<JSONObject> getJSONArrayAsList(
      JSONObject parent, String key) throws JSONException {
    JSONArray array = parent.optJSONArray(key);
    JSONObject object = parent.optJSONObject(key);
    ImmutableList.Builder<JSONObject> builder = ImmutableList.builder();
    if (object != null) {
      builder.add(object);
    }
    if (array != null) {
      for (int i = 0; i < array.length(); i++) {
        builder.add(array.getJSONObject(i));
      }
    }
    return builder.build();
  }

  public static int getFieldAsInt(JSONObject json, String key) {
    return getFieldAsInt(json, key, null);
  }

  public static int getFieldAsInt(JSONObject json, String key, Integer defaultIfMissing) {
    int field = json.optInt(key, Integer.MIN_VALUE);
    if (field != Integer.MIN_VALUE) {
      return field;
    }
    String fieldAsString = json.optString(key);
    if (!Strings.isNullOrEmpty(fieldAsString)) {
      return Integer.parseInt(fieldAsString);
    }
    if (defaultIfMissing == null) {
      throw new IllegalArgumentException("No such field " + key + " in " + json);
    }
    return defaultIfMissing;
  }
}
