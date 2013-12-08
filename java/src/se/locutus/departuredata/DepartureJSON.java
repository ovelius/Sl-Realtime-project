package se.locutus.departuredata;

import java.text.ParseException;
import java.util.Date;

import org.json.JSONException;
import org.json.JSONObject;

import se.locutus.db.TrafficTypes.TrafficType;
import se.locutus.util.ExceptionTracker;
import se.poochoo.ColorAdapter;

public class DepartureJSON extends Departure {

  public DepartureJSON(JSONObject json,
      long sid, boolean extractStopArea, TrafficType trafficType) throws JSONException {
    this.trafficType = trafficType;

    Destination = json.getString("Destination");
    LineNumber = json.optString("LineNumber");
    color = ColorAdapter.getColorFromDepartureProperties(trafficType, json.optString("TransportMode"));
    if (LineNumber == null) {
      LineNumber = String.valueOf(json.getInt("LineNumber"));
    }

    if (extractStopArea) {
      StopAreaName = json.getString("StopAreaName");
    }
    timeTableTime = tryParseAsTime(json.getString("TimeTabledDateTime"));
    expectedTime = tryParseAsTime(json.getString("ExpectedDateTime"));
    DisplayTime = json.getString("DisplayTime");
    SiteId = json.optInt("SiteId");
    realTime = expectedTime != timeTableTime;
    setProperties(sid);
  }

  private long tryParseAsTime(String value) {
    try {
      Date d = TIMESTAMP.parse(value);
      return  d.getTime();
    } catch (ParseException e) {
      ExceptionTracker.reportException(e);
      e.printStackTrace();
    }
    return 0;
  }
}
