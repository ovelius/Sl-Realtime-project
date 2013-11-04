package se.locutus.departuredata;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import se.locutus.connection.DocumentManager;
import se.locutus.util.Clock;
import se.locutus.util.Constants;

public class MetroDeparturesJSON extends MetroDepartures {

  public MetroDeparturesJSON(long sid) throws JSONException {
    this(sid, DocumentManager.getInstance().getDataForUri(buildURI(sid)));
  }

  public MetroDeparturesJSON(long sid, String jsonData) throws JSONException {
    super();
    this.sid = sid;
    this.createTime = Clock.currentTimeMillis();
    JSONObject json = new JSONObject(jsonData);
    json = json.getJSONObject("Departure");
    json = json.getJSONObject("Metros");
    JSONArray departuresJSON = json.optJSONArray("Metro");
    if (departuresJSON != null) {
      for (int i = 0; i < departuresJSON.length(); i++) {
        MetroDepartureJSON departure = new MetroDepartureJSON(
            departuresJSON.getJSONObject(i), stopAreaName == null);
        departures.add(departure);
        if (departure.hasStopAreaName()) {
          stopAreaName = departure.getStopAreaName();
        }
      }
    }
    verifyStopHasMetro();
  }

  private static String buildURI(long siteId) {
    StringBuilder b = new StringBuilder(Constants.URI_METTRO_JSON);
    b.append(siteId);
    return b.toString();
  }
}
