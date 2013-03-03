package se.locutus.sl.realtidhem.config;

import java.util.HashMap;
import java.util.Map;

import se.locutus.sl.realtidhem.R;
import se.locutus.sl.realtidhem.service.UpdateService;
import android.content.Context;
import android.content.SharedPreferences;
import android.preference.PreferenceManager;

public class ConfigurationManager {
  private static final String[] SETTINGKEYS = {"textColor","rightselect","leftselect","autoselect",
    "configurationOK","url","sid","ttype","sindex","windex","wname","sname","dep","stationName",
    "stationRealName", "lat","lng","stationCounty","stationShort","widgetSize","tempSid",
    "tempExpires","tempName","minlength","tempSubIndex","tempDep"};

  public static String getKeyPrefix(int i,int id) {
    if (i == 0)
      return ""+id;
    else
      return i+"_"+id;
  }

  private static void putGenericValue(SharedPreferences.Editor edit, String key, Object value) {
    if (value instanceof Integer) {
      edit.putInt(key, (Integer)value);
    } else if (value instanceof String) {
      edit.putString(key, (String)value);
    } else if (value instanceof Boolean) {
      edit.putBoolean(key, (Boolean)value);
    } else if (value != null) {
      throw new IllegalArgumentException("Invalid value class: " + value.getClass().toString());
    }
  }

  private static void deleteWidgetConfiguration(SharedPreferences.Editor edit,
      SharedPreferences settings, int id ) {
    int stops = settings.getInt("stopCount"+id, 1);
    for (int i = 0; i< stops; i++){
      for (String k : SETTINGKEYS) {
        edit.remove(k+getKeyPrefix(i,id));
      } 
    }
    edit.commit();
  }

  public static void deleteWidget(int appWidgetIds, Context c) {
    SharedPreferences settings = PreferenceManager.getDefaultSharedPreferences(c);
    SharedPreferences.Editor edit = settings.edit();

    deleteWidgetConfiguration(edit,settings,appWidgetIds);
    UpdateService.widgetDeleted(appWidgetIds);

    edit.remove("stopCount"+appWidgetIds);
    edit.remove("configurationOK"+appWidgetIds); 
    edit.commit();
  };

  public static void removeLocationNoStopConfiguration(Context c, int index, int id ) {
    SharedPreferences settings = PreferenceManager.getDefaultSharedPreferences(c);
    SharedPreferences.Editor edit = settings.edit();
    for( String key : SETTINGKEYS) {
      edit.remove(key+getKeyPrefix(index,id));
    }
    edit.commit();
  }

  public static boolean moveConfiguration(int id, Context c, int fromIndex, int toIndex) {
    SharedPreferences settings = PreferenceManager.getDefaultSharedPreferences(c);
    Map<String, ?> allSettings = settings.getAll();
    Map<String, Object> temporary = new HashMap<String, Object>();
    SharedPreferences.Editor edit = settings.edit();

    // Collect values and put them in temporary map.
    for (String key : SETTINGKEYS) {
      String fromKey = key + getKeyPrefix(fromIndex, id);
      String toKey = key + getKeyPrefix(toIndex, id);
      Object value = allSettings.get(fromKey);
      temporary.put(toKey, value);
      putGenericValue(edit, fromKey, allSettings.get(toKey));
    }
    for (Map.Entry<String, Object> entry : temporary.entrySet()) {
      putGenericValue(edit, entry.getKey(), entry.getValue());
    }
    return edit.commit();
  }
  public static boolean moveConfiguration(Context c, int fromIndex, int fromId, int toId) {
    if (fromId == toId) {
      throw new IllegalArgumentException("Cannot move within same widget");
    }
    SharedPreferences settings = PreferenceManager.getDefaultSharedPreferences(c);
    int stops = settings.getInt("stopCount" + toId, -1);

    if (stops > 0) {
      SharedPreferences.Editor edit = settings.edit();

      if (moveConfiguration(c, fromIndex, fromId, stops, toId)) {
        edit.putInt("stopCount"+toId, stops + 1);
        return edit.commit();
      }
    }
    return false;
  }

  public static boolean moveConfiguration(Context c, int fromIndex, int fromId,
      int toIndex, int toId) {
    SharedPreferences settings = PreferenceManager.getDefaultSharedPreferences(c);
    Map<String, ?> allSettings = settings.getAll();
    Map<String, Object> temporary = new HashMap<String, Object>();
    int stopCount = settings.getInt("stopCount" + fromId, -1);

    // Collect values and put them in temporary map.
    for (String key : SETTINGKEYS) {
      String fromKey = key + getKeyPrefix(fromIndex, fromId);
      String toKey = key + getKeyPrefix(toIndex, toId);
      Object value = allSettings.get(fromKey);
      temporary.put(toKey, value);
    }
    removeLocationConfiguration(c, fromIndex, fromId, toId != fromId);

    SharedPreferences.Editor edit = settings.edit();
    for (Map.Entry<String, Object> entry : temporary.entrySet()) {
      putGenericValue(edit, entry.getKey(), entry.getValue());
    }

    // Make sure stopcount remains unchanged.
    if (fromId == toId) {
      edit.putInt("stopCount" + fromId, stopCount);
    }
    return edit.commit();
  }

  public static void removeLocationConfiguration(Context c, int index, int id, boolean replace) {
    SharedPreferences settings = PreferenceManager.getDefaultSharedPreferences(c);
    SharedPreferences.Editor edit = settings.edit();
    int stops = settings.getInt("stopCount"+id, 1);
    int replaceWith = stops-1;
    if (replaceWith == 0) {
      throw new RuntimeException("Cant remove this crap!");
    } else if(replaceWith == index || !replace) {
      for (String key : SETTINGKEYS) {
        edit.remove(key+getKeyPrefix(index,id));
      }
    } else {
      Map<String, ?> set = settings.getAll(); 
      for (String key : SETTINGKEYS) {
        Object v = set.get(key+getKeyPrefix(replaceWith, id));
        putGenericValue(edit, key+getKeyPrefix(index, id), v);
        edit.remove(key+getKeyPrefix(replaceWith,id));
      }
    }
    edit.putInt("stopCount"+id, stops-1);
    edit.commit();
  }

  public static void deleteWidget(int[] appWidgetIds, Context c) {
    for (int i = 0; i< appWidgetIds.length; i++) {
      deleteWidget(appWidgetIds[i], c);
    }
  }
}
