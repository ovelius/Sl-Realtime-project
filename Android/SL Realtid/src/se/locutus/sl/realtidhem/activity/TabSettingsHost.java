package se.locutus.sl.realtidhem.activity;


import java.util.Locale;

import se.locutus.sl.realtidhem.R;
import se.locutus.sl.realtidhem.config.WidgetConfiguration;
import se.locutus.sl.realtidhem.service.UpdateService;

import android.app.TabActivity;
import android.appwidget.AppWidgetManager;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.Resources;
import android.os.Bundle;
import android.preference.PreferenceManager;
import android.widget.TabHost;
import android.widget.Toast;

public class TabSettingsHost extends TabActivity {

  private int mAppWidgetId;
  private int widgetSize;
  private int type = -1;
  private SharedPreferences settings;

  private void addExtras(Intent i) {
    i.putExtra("type", type);
    i.putExtra("widgetSize", widgetSize);
    i.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,  mAppWidgetId);
  }

  @Override
  protected void onCreate(Bundle savedInstanceState) {
    super.onCreate(savedInstanceState);
    setContentView(R.layout.tabsettings);
    settings = PreferenceManager.getDefaultSharedPreferences(getBaseContext());

    if(settings.contains("locale")) {
      Locale locale = new Locale(settings.getString("locale", "sv"));
      Locale.setDefault(locale);
      android.content.res.Configuration config = new android.content.res.Configuration();
      config.locale = locale;
      getBaseContext().getResources().updateConfiguration(config,
          getBaseContext().getResources().getDisplayMetrics());
    }

    Intent i = getIntent();
    Bundle extras = i.getExtras();
    mAppWidgetId =AppWidgetManager.INVALID_APPWIDGET_ID;
    if (extras != null) {
      mAppWidgetId = extras.getInt(AppWidgetManager.EXTRA_APPWIDGET_ID,
          AppWidgetManager.INVALID_APPWIDGET_ID);

      if (config != null && config.getID() !=mAppWidgetId)
        config = null;

      type = extras.getInt("type",-1);
      widgetSize = extras.getInt("widgetSize");
    }

    Resources res = getResources();
    TabHost tabHost = this.getTabHost();
    TabHost.TabSpec spec;
    Intent intent;

    // Add the list of stops activity.
    intent = new Intent().setClass(this,  ListStops.class);
    addExtras(intent);
    spec = tabHost.newTabSpec("stops").setIndicator(
        getResources().getString(R.string.stops),
        res.getDrawable(R.drawable.stops)).setContent(intent);
    tabHost.addTab(spec);

    // Add the widgetconfiguration activity.
    if (widgetSize != WidgetConfiguration.WIDGET_SIZE_BALL) {
      intent = new Intent().setClass(this, WidgetSettings.class);
      addExtras(intent);
      spec = tabHost.newTabSpec("wsettings").setIndicator(
          getResources().getString(R.string.widgetsettings),
          res.getDrawable(R.drawable.settings))
              .setContent(intent);
          tabHost.addTab(spec);
    }

    // Add the common settins activity.
    intent = new Intent().setClass(this, GlobalSettings.class);
    addExtras(intent);
    spec = tabHost.newTabSpec("settings").setIndicator(
        getResources().getString(R.string.commonsettings),
        res.getDrawable(android.R.drawable.ic_menu_manage))
            .setContent(intent);
    tabHost.addTab(spec);
    tabHost.setCurrentTab(0);
  }

  @Override
  protected void onPause() {
    super.onPause();
    if (config == null) {
      setResult(RESULT_CANCELED);
    } else {
      Intent resultValue = new Intent();
      resultValue.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, mAppWidgetId);
      this.setResult(RESULT_OK,resultValue);
    }
  }

  @Override
  protected void onNewIntent(Intent intent) {
    super.onNewIntent(intent);
    setIntent(intent);
    onCreate(new Bundle());
  }

  @Override
  protected void onResume() {
    super.onResume();
    if( config != null && !config.hasMultipleLocations()){
      Toast.makeText(this, this.getResources().getString(R.string.pressBack),
          Toast.LENGTH_SHORT).show();
    }
  }

  @Override
  protected void onDestroy() {
    super.onDestroy();
    if( this.isFinishing() &&  config != null) {
      Intent i = new Intent(this, UpdateService.class);
      stopService(i);
      Intent is = new Intent(this, UpdateService.class);
      startService(is);
      config = null;
    }
  }

  private static WidgetConfiguration config;
  public static boolean hasConfig() {
    return config != null;
  }

  public static void setConfig(WidgetConfiguration config) {
     TabSettingsHost.config = config;
  }
  public static WidgetConfiguration getConfig() {
    return config;
  }
}
