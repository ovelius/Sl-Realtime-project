package se.locutus.sl.realtidhem;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.TreeSet;

import org.json.JSONException;
import org.json.JSONObject;

import se.locutus.proto.Messages;
import se.locutus.proto.Messages.RequestData.Builder;
import se.locutus.proto.Messages.ResponseData;
import se.locutus.sl.realtidhem.popups.DeviationContext;
import se.locutus.sl.realtidhem.service.UpdateService;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.SharedPreferences.Editor;
import android.preference.PreferenceManager;
import android.text.TextUtils;

public class DeviationMessageFilter implements RPCLocal{

  public static final int HANDLE = 0x0;
  public static final int IGNORE = 0x1;

  private class Deviation {
    String id;
    String message;
    long expires;

    public Deviation(String id, String message, long expires) {
      this.id = id;
      this.message = message;
      this.expires = expires;
    }

    public Deviation(String id, SharedPreferences settings) {
      this.message = settings.getString("devation-message-"+id, "");
      this.expires = settings.getLong("deviation-expires-"+id, 0);
    }

    public boolean deleteFromSettings(SharedPreferences settings) {
      Editor edit = settings.edit();
      edit.remove("devation-message-"+id);
      edit.remove("deviation-expires-"+id);
      return edit.commit();
    }

    public boolean saveToSettings(SharedPreferences settings) {
      Editor edit = settings.edit();
      edit.putString("devation-message-"+id, message);
      edit.putLong("deviation-expires-"+id, expires);
      return edit.commit();
    }
  }

  private final int DEVIATION_ACTION;
  private final Context context;
  // Dimissed deviations IDs.
  private static TreeSet<String> dismissedDeviations = new TreeSet<String>();
  // Deviations we have seen.
  private static HashMap<String, Deviation> allDeviations = 
      new HashMap<String, Deviation>();
  // Widget key to deviation ids.
  private static HashMap<String, HashSet<String>> widgetDeviations = 
      new HashMap<String, HashSet<String>>();

  public static void dismissDeviation(SharedPreferences settings, String devId) {
    dismissedDeviations.add(devId);
    storeDismissed(settings);
  }

  public static boolean hasDeviations(int widgetId, int stopIndex) {
    String widgetKey = widgetId+"_"+stopIndex; 
    return widgetDeviations.get(widgetKey) != null;
  }

  public static void showDeviations(Context context, int widgetId, int stopIndex) {
    Intent i = new Intent(context,DeviationContext.class);
    String widgetKey = widgetId+"_"+stopIndex; 
    HashSet<String> devsIds = widgetDeviations.get(widgetKey);
    if(devsIds != null) {
      for(String key : devsIds) {
        i.putExtra(key, allDeviations.get(key).message);
      }
      i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
      context.startActivity(i);
    }
  }

  public static boolean storeDismissed(SharedPreferences settings) {
    String dismissedDeviations = 
        TextUtils.join(",", DeviationMessageFilter.dismissedDeviations);
    Editor edit = settings.edit();
    edit.putString("dissmissedDeviations", dismissedDeviations);
    return edit.commit();
  }

  public static boolean storeAll(SharedPreferences settings) {
    Editor edit = settings.edit();
    for (String id : DeviationMessageFilter.dismissedDeviations) {
      Deviation d = allDeviations.get(id);
      d.saveToSettings(settings);
    }
    return edit.commit();
  }

  public DeviationMessageFilter(Context context, SharedPreferences settings){
    this.DEVIATION_ACTION = Integer.parseInt(settings.getString("devaction", "0"));
    long now = System.currentTimeMillis();
    String dismissedDeviations = settings.getString("dissmissedDeviations", "");
    for (String id : TextUtils.split(dismissedDeviations, ",")) {
      Deviation deviation = new Deviation(id, settings);
      if (deviation.expires < now) {
        deviation.deleteFromSettings(settings);
        continue;
      }
      DeviationMessageFilter.dismissedDeviations.add(id);
      allDeviations.put(id, deviation);
    }
    this.context = context;
  }

  @Override
  public void parseMessage(JSONObject data, int widgetId, int stopIndex, UpdateService service) throws JSONException {
    if(this.DEVIATION_ACTION == IGNORE) return;
    if(!data.has("dev")) return;
    String widgetKey = widgetId+"_"+stopIndex; 
    boolean launch = false;
    Intent i = new Intent(context,DeviationContext.class);
    @SuppressWarnings("unchecked")
    Iterator<String> keys = data.keys();
    while(keys.hasNext()) {
      String key = keys.next();
      if(key.startsWith("d-")){
        String id = key.substring(2);
        String expireKey = "expires"+id;
        long expiresTimestamp = Long.valueOf(data.getString(expireKey));
        Deviation d = new Deviation(id, data.getString(key), expiresTimestamp);
        allDeviations.put(id,  d);
        HashSet<String> widgetDev = widgetDeviations.get(widgetKey);
        if (widgetDev == null) {
          widgetDev = new HashSet<String>();
          widgetDeviations.put(widgetKey, widgetDev);
        }
        widgetDev.add(id);
        d.saveToSettings(PreferenceManager.getDefaultSharedPreferences(context));
        if(!dismissedDeviations.contains(id)) {
          i.putExtra(id, data.getString(key));
          launch = true;
        }
      }
    }
    if(launch) {
      i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
      context.startActivity(i);
    }
  }

  HashMap<String, Long> lastDeviationCheck = new HashMap<String, Long>();
  public static final long UPDATE_INTERVAL = 1000*60*30;

  @Override
  public void sendMessage(HashMap<String, String> messages, int widgetId, int stopIndex) {
    String widgetKey = widgetId+"_"+stopIndex; 
    if (lastDeviationCheck.get(widgetKey) == null  || 
        lastDeviationCheck.get(widgetKey) < System.currentTimeMillis()) {
      messages.put("dev", "y");
      lastDeviationCheck.put(widgetKey, System.currentTimeMillis() + UPDATE_INTERVAL);
    } 
  }

  @Override
  public void sendMessage(Builder builder, int widgetId, int stopIndex) {
    String widgetKey = widgetId+"_"+stopIndex; 
    if (lastDeviationCheck.get(widgetKey) == null  || 
        lastDeviationCheck.get(widgetKey) < System.currentTimeMillis()) {
      lastDeviationCheck.put(widgetKey, System.currentTimeMillis() + UPDATE_INTERVAL);
      builder.setDeviatons(true);
    } 
  }

  @Override
  public void parseMessage(ResponseData response, int widgetId, int stopIndex,
      UpdateService service) {
    if(this.DEVIATION_ACTION == IGNORE) return;
    if(response.getDeviationsCount() == 0) return;
    String widgetKey = widgetId+"_"+stopIndex; 
    boolean launch = false;
    Intent i = new Intent(context, DeviationContext.class);

    for (Messages.Deviation deviation: response.getDeviationsList()) {
      String id = deviation.getKey();
      Deviation d = new Deviation(id, deviation.getMessage(),
          deviation.getExpires());
      allDeviations.put(id,  d);
      HashSet<String> widgetDev = widgetDeviations.get(widgetKey);
      if (widgetDev == null) {
        widgetDev = new HashSet<String>();
        widgetDeviations.put(widgetKey, widgetDev);
      }
      widgetDev.add(deviation.getKey());
      d.saveToSettings(PreferenceManager.getDefaultSharedPreferences(context));
      if(!dismissedDeviations.contains(id)) {
        i.putExtra(id, deviation.getMessage());
        launch = true;
      }
    }
    if(launch) {
      i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
      context.startActivity(i);
    }
  }
}
