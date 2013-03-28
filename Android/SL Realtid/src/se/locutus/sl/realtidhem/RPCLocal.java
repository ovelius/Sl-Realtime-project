package se.locutus.sl.realtidhem;

import java.util.HashMap;

import org.json.JSONException;
import org.json.JSONObject;

import se.locutus.proto.Messages.RequestData;
import se.locutus.proto.Messages.ResponseData;
import se.locutus.sl.realtidhem.service.UpdateService;

public interface RPCLocal {
  public void parseMessage(JSONObject data, int widgetId, int stopIndex, UpdateService service) throws JSONException;
  public void sendMessage(HashMap<String,String> messages, int widgetId, int stopIndex);

  public void sendMessage(RequestData.Builder builder, int widgetId, int stopIndex);
  public void parseMessage(ResponseData response, int widgetId, int stopIndex, UpdateService service);
}
