package se.locutus.departuredata;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import com.google.common.collect.ImmutableList;

public class JSONUtils {

  public static ImmutableList<JSONObject> getJSONArrayAsList(JSONObject parent, String key) throws JSONException {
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
}
