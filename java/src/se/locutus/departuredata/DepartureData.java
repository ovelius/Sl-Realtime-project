package se.locutus.departuredata;

import org.json.JSONException;
import org.json.JSONObject;

import se.locutus.db.TrafficTypes.TrafficType;
import se.poochoo.ColorAdapter;

public class DepartureData {

  private final String departureName;
  private long departureTime;
  private boolean realtime;
  protected TrafficType trafficType;
  protected int color = ColorAdapter.UNKNOWN_COLOR;

  /**
   * Constructor for metro data.
   * {"Destination":"Hagsätra","DisplayTime":"Nu","LineNumber":"19"}
   * @throws JSONException 
   */
  public DepartureData(JSONObject json) throws JSONException {
    this.departureName = json.getString("LineNumber") + " " + json.getString("Destination"); 
  }

  /**
   * For regular departures.
   * {"Destination":"Roslagstull","Deviations":[], "DisplayTime":"Nu",
   * "ExpectedDateTime":"\/Date(1387750744000+0100)\/", "LineNumber":"53",
   * "SiteId":9001,"StopAreaName":"Centralen","StopAreaNumber":10537,"StopPointDesignation":"",
   * "StopPointNumber":10842,"TimeTabledDateTime":"\/Date(1387750680000+0100)\/","TransportMode":"BUS"}
   * @throws JSONException 
   */
  public DepartureData(JSONObject json, TrafficType trafficType) throws JSONException {
    this.trafficType = trafficType;
    this.departureName = json.getString("LineNumber") + " " + json.getString("Destination");
    
  }
  
}
