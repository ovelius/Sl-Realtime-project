package se.locutus.departuredata;

import java.text.ParseException;
import java.util.Date;
import java.util.Map;

import se.locutus.db.TrafficTypes.TrafficType;
import se.locutus.util.ExceptionTracker;

public class DepartureJSON extends Departure {

  public DepartureJSON(Map<String, String> data,
      long sid, boolean extractStopArea, TrafficType trafficType) {
    this.trafficType = trafficType;

    Destination = data.get("Destination");
    LineNumber = data.get("LineNumber");
    if (extractStopArea) {
      StopAreaName = data.get("StopAreaName");
    }
    timeTableTime = tryParseAsTime(data.get("TimeTabledDateTime"));
    expectedTime = tryParseAsTime(data.get("ExpectedDateTime"));
    DisplayTime = data.get("DisplayTime");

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
