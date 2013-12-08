package se.locutus.departuredata;

import java.util.List;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import com.google.common.collect.Lists;

import se.locutus.connection.DocumentManager;
import se.locutus.db.PositionMapping;
import se.locutus.db.PositionQuery;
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
    PositionMapping mapping = PositionQuery.getAndVerifyMapping(sid);
    this.sid = sid;
    this.createTime = Clock.currentTimeMillis();
    boolean added = false;
    try {
      JSONObject json = new JSONObject(jsonData);
      json = json.getJSONObject("DPS");
      added |= addOfType(mapping, json, "Buses", "DpsBus", TrafficType.BUS);
      added |= addOfType(mapping, json, "Trams", "DpsTram", TrafficType.TRAM);
      added |= addOfType(mapping, json, "Trains", "DpsTrain", TrafficType.TRAIN);
      Statistics.report("DeparturesJSONConstructed");
    } catch (JSONException e) {
      System.err.println("Invalid Json for sid " + sid + ": '" + jsonData + "' e:" + e);
      ExceptionTracker.reportException(e);
      throw new RuntimeException(e);
    }
    checkForNewDepartures(added);
  }

  private boolean addOfType(PositionMapping mapping, JSONObject json, String outerKey, String innerKey, TrafficType type)
      throws JSONException {
    boolean added = false;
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
          if (departure.isValid((int) sid)) {
            departures.add(departure);
          }
          added = true;
        }
      }
    }
    if (added && mapping != null) {
      if (!mapping.hasTrafficType(type)) {
        Statistics.report("updateTrafficTypeOnDepatureJSONLoad");
        mapping.setTrafficTypeWriteThrough(type);
        return true;
      }
    }
    return false;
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
