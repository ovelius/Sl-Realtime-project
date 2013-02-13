package se.locutus.sl.realtidhem;

import java.util.HashMap;

import org.json.JSONException;
import org.json.JSONObject;

import se.locutus.sl.realtidhem.service.UpdateService;

public interface RPCLocal {
  public void parseMessage(JSONObject data, int widgetId, int stopIndex, UpdateService service) throws JSONException;
  public void sendMessage(HashMap<String,String> messages, int widgetId, int stopIndex);
}
