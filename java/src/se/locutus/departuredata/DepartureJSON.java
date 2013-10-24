package se.locutus.departuredata;

import java.text.ParseException;
import java.util.Date;
import java.util.Map;

import se.locutus.db.TrafficTypes.TrafficType;
import se.locutus.util.ExceptionTracker;

public class DepartureJSON extends Departure {

  public DepartureJSON(Map<String, Object> data,
      long sid, boolean extractStopArea, TrafficType trafficType) {
    this.trafficType = trafficType;

    Destination = (String)data.get("Destination");
    if (data.get("LineNumber") instanceof String) {
      LineNumber = (String) data.get("LineNumber");
    } else {
      int lineNumber = ((Double)data.get("LineNumber")).intValue();
      LineNumber = String.valueOf(lineNumber);
    }
    if (extractStopArea) {
      StopAreaName = (String)data.get("StopAreaName");
    }
    timeTableTime = tryParseAsTime((String)data.get("TimeTabledDateTime"));
    expectedTime = tryParseAsTime((String)data.get("ExpectedDateTime"));
    DisplayTime = (String)data.get("DisplayTime");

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
