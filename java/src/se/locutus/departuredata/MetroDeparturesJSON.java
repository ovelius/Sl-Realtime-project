package se.locutus.departuredata;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import se.locutus.util.Clock;

public class MetroDeparturesJSON extends MetroDepartures {

  public MetroDeparturesJSON(long sid) {
    //this(sid, DocumentManager.getInstance().getDataForUri(buildUri(sid)));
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
}
