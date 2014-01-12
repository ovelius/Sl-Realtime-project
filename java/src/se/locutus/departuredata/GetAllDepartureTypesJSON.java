package se.locutus.departuredata;

import java.util.List;

import org.json.JSONException;
import org.json.JSONObject;

import com.google.common.collect.ImmutableList;

import se.locutus.connection.DocumentManager;
import se.locutus.util.Constants;

public class GetAllDepartureTypesJSON {

  private final long sid;
  private List<DepartureData> departures;

  public GetAllDepartureTypesJSON(long sid) {
    this.sid = sid;
  }

  public void load(DocumentManager documentManager) throws JSONException {
    String data = documentManager.getDataForUri(buildURI());
    JSONObject json = new JSONObject(data);
    ImmutableList<JSONObject> metros = JSONUtils.getJSONArrayAsList(json, "Metros");
  }

  public String buildURI() {
    StringBuilder sb = new StringBuilder("/sl/realtid2/GetAllDepartureTypes.json/");
    sb.append(sid);
    sb.append("/90?key=");
    sb.append(Constants.REALTIME2_KEY);
    return sb.toString();
  }
}
