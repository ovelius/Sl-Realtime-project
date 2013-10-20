package se.locutus.departuredata;

import java.util.List;
import java.util.Map;

import com.google.common.collect.Lists;

import se.locutus.connection.DocumentManager;
import se.locutus.db.TrafficTypes.TrafficType;
import se.locutus.util.Clock;
import se.locutus.util.Constants;
import se.locutus.util.Debug;
import se.poochoo.Statistics;

public class DeparturesJSON extends Departures {

  public DeparturesJSON(long sid) {
    this(sid, DocumentManager.getInstance().getDataForUri(buildUri(sid)));
  }

  public DeparturesJSON(long sid, String jsonData) {
    this.sid = sid;
    this.createTime = Clock.currentTimeMillis();
    Map<String, Object> data =
        JSONUtil.mapFromKey(JSONUtil.mapFromJSON(jsonData), "DPS");
    addOfType(data, "Buses", "DpsBus", TrafficType.BUS);
    addOfType(data, "Trams", "DpsTram", TrafficType.TRAM);
    addOfType(data, "Trains", "DpsTrain", TrafficType.TRAIN);
    Statistics.report("DeparturesJSONConstructed");
  }

  private void addOfType(Map<String, Object> data, String outerKey, String innerKey, TrafficType type) {
    if (data.containsKey(outerKey)) {
      Map<String, Object> outerData = JSONUtil.mapFromKey(data, outerKey);
      if (!outerData.isEmpty()) {
        Object innerKeyObject = outerData.get(innerKey);
        List<Object> list = null;
        if (innerKeyObject instanceof List) {
          list = JSONUtil.listFromKey(outerData, innerKey);
        } else {
          list = Lists.newArrayList(innerKeyObject);
        }
        for (Object object : list) {
          @SuppressWarnings("unchecked")
          Map<String, String> departureData = (Map<String, String>)object;
          DepartureJSON departure = new DepartureJSON(departureData, sid, stopAreaName == null, type);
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

  public static void main(String[] e) {
    Debug.enable();/*
    ConnectionManager manager = new ConnectionManager();
    String data = manager.getConnection(100).Request("/sl/realtid/GetDpsDepartures.json?key=8fbd90b5dbc153fbbe04a4aa1389f4e2&siteId=1002&timeWindow=60");
    */
    new DeparturesJSON(1002);
  }

}
