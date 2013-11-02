package se.locutus.departuredata;

import org.json.JSONException;
import org.json.JSONObject;

public class MetroDepartureJSON extends MetroDeparture {

  public MetroDepartureJSON(JSONObject json, boolean extractStationName) throws JSONException {
    super();
    DisplayRow1 = json.getString("DisplayRow1");
    DisplayRow2 = json.getString("DisplayRow2");
    if (extractStationName) {
      StopAreaName = json.getString("StationName");
    }
    setProperties();
  }
}
