package se.locutus.departuredata;

import java.util.List;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import com.google.common.collect.Lists;

import se.locutus.connection.DocumentManager;
import se.locutus.db.TrafficTypes.TrafficType;
import se.locutus.util.Clock;
import se.locutus.util.Constants;
import se.locutus.util.Debug;
import se.locutus.util.ExceptionTracker;
import se.poochoo.Statistics;

public class DeparturesJSON extends Departures {

  public DeparturesJSON(long sid) throws JSONException {
    this(sid, DocumentManager.getInstance().getDataForUri(buildUri(sid)));
  }

  public DeparturesJSON(long sid, String jsonData) {
    this.sid = sid;
    this.createTime = Clock.currentTimeMillis();
    try {
      JSONObject json = new JSONObject(jsonData);
      json = json.getJSONObject("DPS");
      addOfType(json, "Buses", "DpsBus", TrafficType.BUS);
      addOfType(json, "Trams", "DpsTram", TrafficType.TRAM);
      addOfType(json, "Trains", "DpsTrain", TrafficType.TRAIN);
      Statistics.report("DeparturesJSONConstructed");
    } catch (JSONException e) {
      System.err.println("Invalid Json for sid " + sid + ": '" + jsonData + "' e:" + e);
      ExceptionTracker.reportException(e);
      throw new RuntimeException(e);
    }
  }

  private void addOfType(JSONObject json, String outerKey, String innerKey, TrafficType type)
      throws JSONException {
    if (json.optJSONObject(outerKey) != null) {
      json = json.getJSONObject(outerKey);
      if (json.has(innerKey)) {
        JSONArray departuresJSON = json.optJSONArray(innerKey);
        JSONObject singleDepartureJSON = json.optJSONObject(innerKey);
        List<JSONObject> departuresJSONList = Lists.newArrayList();
        if (departuresJSON != null) {
          for (int i = 0; i< departuresJSON.length(); i++) {
            departuresJSONList.add(departuresJSON.getJSONObject(i));
          }
        }
        if (singleDepartureJSON != null) {
          departuresJSONList.add(singleDepartureJSON);
        }
        for (JSONObject departureJSON : departuresJSONList) {
          DepartureJSON departure = new DepartureJSON(
              departureJSON, sid, stopAreaName == null, type);
          if (departure.hasStopAreaName()) {
            stopAreaName = departure.getStopAreaName();
          }
          departures.add(departure);
        }
      }
    }
  }

  private static String buildUri(long sid) {
    StringBuilder sb = new StringBuilder("/sl/realtid/GetDpsDepartures.json?key=");
    sb.append(Constants.REALTIME_KEY);
    sb.append("&siteId=");
    sb.append(sid);
    sb.append("&timeWindow=60");
    return sb.toString();
  }

  public static void main(String[] e) throws JSONException {
    Debug.enable();
    new DeparturesJSON(6000);
  }

}
