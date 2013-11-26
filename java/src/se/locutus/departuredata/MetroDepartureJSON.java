package se.locutus.departuredata;

import org.json.JSONException;
import org.json.JSONObject;

import se.poochoo.ColorAdapter;

public class MetroDepartureJSON extends MetroDeparture {

  public MetroDepartureJSON(JSONObject json, boolean extractStationName) throws JSONException {
    super();
    DisplayRow1 = json.optString("DisplayRow1");
    DisplayRow2 = json.optString("DisplayRow2");
    if (DisplayRow1 == null) {
      DisplayRow1 = "";
    }
    if (DisplayRow2 == null) {
      DisplayRow2 = "";
    }
    if (extractStationName) {
      StopAreaName = json.getString("StationName");
    }
    color = ColorAdapter.getColorForMetro(json.optString("GroupOfLine"));
    setProperties();
  }

  @Override
  public boolean isValid() {
	  return !"{}".equals(DisplayRow1);
  }
}
