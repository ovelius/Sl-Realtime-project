package se.locutus.departuredata;

import java.util.Map;

import se.locutus.connection.DocumentManager;
import se.locutus.util.Clock;

public class MetroDeparturesJSON extends MetroDepartures {

  public MetroDeparturesJSON(long sid) {
  //  this(sid, DocumentManager.getInstance().getDataForUri(buildUri(sid)));
  }

  public MetroDeparturesJSON(long sid, String jsonData) {
    super();
    this.sid = sid;
    this.createTime = Clock.currentTimeMillis();
    Map<String, Object> data =
        JSONUtil.mapFromKey(JSONUtil.mapFromJSON(jsonData), "Departure");
    data = JSONUtil.mapFromKey(data, "Metros");
  }
}
