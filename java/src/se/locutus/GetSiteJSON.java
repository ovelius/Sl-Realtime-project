package se.locutus;

import java.util.Map;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import se.locutus.connection.DocumentManager;

import com.google.common.collect.Maps;

public class GetSiteJSON {
  private Map<Integer, String> values = Maps.newHashMap();

  public GetSiteJSON(String query) throws JSONException {
    this(new JSONObject(DocumentManager.getInstance().getDataForUri(
        buildURI(query))));
  }

  public GetSiteJSON(JSONObject json) throws JSONException {
    JSONObject Hafas = json.getJSONObject("Hafas");
    JSONObject Sites = Hafas.getJSONObject("Sites");
    JSONObject Site = Sites.optJSONObject("Site");
    JSONArray SiteArray = Sites.optJSONArray("Site");
    if (Site != null) {
      addResult(Site);
    }
    if (SiteArray != null) {
      for (int i = 0; i < SiteArray.length(); i++) {
        addResult(SiteArray.getJSONObject(i));
      }
    }
  }

  private void addResult(JSONObject json) {
    values.put(json.optInt("Number"), json.optString("Name"));
  }

  public static String buildURI(String query) {
    return "/sl/realtid/GetSite.json?key=8fbd90b5dbc153fbbe04a4aa1389f4e2&stationSearch="
        + query;
  }

  public Map<Integer, String> getValues() {
    return values;
  }

  public String toString() {
    return values.toString();
  }

  public static void main(String[] args) throws JSONException {
    System.err.println("" + new GetSiteJSON("Kista"));
  }
}
