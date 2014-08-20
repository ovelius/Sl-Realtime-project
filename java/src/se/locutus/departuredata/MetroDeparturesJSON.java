package se.locutus.departuredata;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import se.locutus.connection.DocumentManager;
import se.locutus.db.PositionQuery;
import se.locutus.util.Constants;
import se.poochoo.Statistics;

public class MetroDeparturesJSON extends MetroDepartures {

  public MetroDeparturesJSON(long sid, PositionQuery positionQuery) throws JSONException {
    this(sid, DocumentManager.getInstance().getDataForUri(buildURI(sid)), positionQuery);
  }

  public MetroDeparturesJSON(Long sid, String jsonData, PositionQuery positionQuery) throws JSONException {
    super(sid, positionQuery);
    JSONObject json = new JSONObject(jsonData);
    json = json.getJSONObject("Departure");
    json = json.optJSONObject("Metros");
    if (json != null) {
      JSONArray departuresJSON = json.optJSONArray("Metro");
      if (departuresJSON != null) {
        for (int i = 0; i < departuresJSON.length(); i++) {
          MetroDepartureJSON departure = new MetroDepartureJSON(
              departuresJSON.getJSONObject(i), stopAreaName == null);
          if (departure.isValid(sid.intValue())) {
            departures.add(departure);
            if (departure.hasStopAreaName()) {
              stopAreaName = departure.getStopAreaName();
            }
          }
        }
      }
      JSONObject singleMetro = json.optJSONObject("Metro");
      if (singleMetro != null) {
        MetroDepartureJSON departure = new MetroDepartureJSON(
            singleMetro, stopAreaName == null);
        if (departure.isValid(sid.intValue())) {
          departures.add(departure);
	      if (departure.hasStopAreaName()) {
            stopAreaName = departure.getStopAreaName();
          }
        }
      }
    }
    verifyStopHasMetro();
    Statistics.report("MetroDeparturesJSONConstructed");
  }

  private static String buildURI(long siteId) {
    StringBuilder b = new StringBuilder(Constants.URI_METTRO_JSON);
    b.append(siteId);
    return b.toString();
  }
}
