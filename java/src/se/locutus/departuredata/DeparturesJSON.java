package se.locutus.departuredata;

import java.util.List;
import java.util.Map;

import se.locutus.db.TrafficTypes.TrafficType;
import se.locutus.util.Clock;

public class DeparturesJSON extends Departures {

  public DeparturesJSON(long sid, String jsonData) {
    this.sid = sid;
    this.createTime = Clock.currentTimeMillis();
    Map<String, Object> data =
        JSONUtil.mapFromKey(JSONUtil.mapFromJSON(jsonData), "DPS");
    addOfType(data, "Buses", "DpsBus", TrafficType.BUS);
    addOfType(data, "Trams", "DpsTram", TrafficType.TRAM);
    addOfType(data, "Trains", "DpsTrain", TrafficType.TRAIN);
  }

  private void addOfType(Map<String, Object> data, String outerKey, String innerKey, TrafficType type) {
    if (data.containsKey(outerKey)) {
      List<Object> list = JSONUtil.listFromKey(JSONUtil.mapFromKey(data, outerKey), innerKey);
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

  public static void main(String[] e) {
    /*Debug.enable();
    ConnectionManager manager = new ConnectionManager();
    String data = manager.getConnection(100).Request("/sl/realtid/GetDpsDepartures.json?key=8fbd90b5dbc153fbbe04a4aa1389f4e2&siteId=1002&timeWindow=60");
    new DeparturesJSON(11, data);*/
  }

}
