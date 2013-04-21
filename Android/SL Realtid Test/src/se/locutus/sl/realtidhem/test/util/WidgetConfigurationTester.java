package se.locutus.sl.realtidhem.test.util;

import android.content.Context;
import android.content.SharedPreferences;
import se.locutus.sl.realtidhem.config.WidgetConfiguration;
import se.locutus.sl.realtidhem.util.ContentExtractors;

public class WidgetConfigurationTester extends WidgetConfiguration {

  private final SharedPreferences settings;
  public WidgetConfigurationTester(SharedPreferences settings, int id,
      Context ctx) {
    super(settings, id, ctx);
    this.settings = settings;
  }

  public WidgetConfigurationTester addSubWayStop() {
    return addSubWayStop("9999", "TestMetro", 1);
  }
  public WidgetConfigurationTester addSubWayStop(String sid, String name, int sindex) {
    int locationCount = settings.getInt("stopCount" + id, 0);
    SharedPreferences.Editor edit = settings.edit();
    edit.putInt("stopCount" + id, locationCount + 1);
    edit.putString("sid" + getKey(locationCount), sid);
    edit.putInt("sindex" + getKey(locationCount), sindex);
    edit.putInt("ttype" + getKey(locationCount), ContentExtractors.METRO);
    edit.putString("stationName" + getKey(locationCount), name);
    edit.commit();
    reconfigure(settings);
    return this;
  }

  public WidgetConfigurationTester addDepartureStop() {
    return addDepartureStop("9999", "TestDeparture", "178 Kista,176 Hammarby Sjöstad");
  }
  public WidgetConfigurationTester addDepartureStop(String sid, String name, String dep) {
    int locationCount =  settings.getInt("stopCount" + id, 0);
    SharedPreferences.Editor edit = settings.edit();
    edit.putInt("stopCount" + id, locationCount + 1);
    edit.putString("sid" + getKey(locationCount), sid);
    edit.putString("dep" + getKey(locationCount), android.net.Uri.encode(dep));
    edit.putInt("ttype" + getKey(locationCount), ContentExtractors.COMBINED);
    edit.putString("stationName" + getKey(locationCount), name);
    edit.commit();
    reconfigure(settings);
    return this;
  }
}
