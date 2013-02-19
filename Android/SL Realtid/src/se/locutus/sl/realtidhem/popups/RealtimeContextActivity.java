package se.locutus.sl.realtidhem.popups;

import java.util.HashMap;

import se.locutus.sl.realtidhem.DeviationMessageFilter;
import se.locutus.sl.realtidhem.R;
import se.locutus.sl.realtidhem.activity.TabSettingsHost;
import se.locutus.sl.realtidhem.config.WidgetConfiguration;
import se.locutus.sl.realtidhem.service.UpdateService;
import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.Dialog;
import android.appwidget.AppWidgetManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.preference.PreferenceManager;
import android.util.Log;
import android.view.View;
import android.view.View.OnClickListener;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.TextView;


public class RealtimeContextActivity extends Activity {

  private static final int CLOSECONFIG_REQUEST = 0x2;
  private long resumeTime;
  private UpdateService service;
  private int widgetId, widgetLocationIndex;
  private String locationName;
  private double lat, lng;
  private double locationLat, locationLng;
  private String url;
  private boolean locked = false;

  @Override
  protected void onCreate(Bundle savedInstanceState) {
    super.onCreate(savedInstanceState);
    setContentView(R.layout.realtimedialog);
    service = UpdateService.getInstance();
    Intent intent = getIntent();

    if (service == null || 
        !intent.hasExtra("locationIndex") || 
        !intent.hasExtra(AppWidgetManager.EXTRA_APPWIDGET_ID) ||
        !intent.hasExtra("locationName")) {
      Log.w(RealtimeContextActivity.class.toString(), 
          "Starting without service or missing widget id");
      finish(); 
    }

    widgetId = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, -1);
    widgetLocationIndex = intent.getIntExtra("locationIndex", -1);
    locationName = intent.getStringExtra("locationName");

    if (intent.hasExtra("lat")) {
      View closeToMeView = (View)findViewById(R.id.closetome);
      closeToMeView.setVisibility(View.VISIBLE);
      lat = intent.getDoubleExtra("lat", 0.0);
      lng = intent.getDoubleExtra("lng", 0.0);
    }

    if (intent.hasExtra("locationLat")) {
      locationLat = intent.getDoubleExtra("locationLat", 0.0);
      locationLng = intent.getDoubleExtra("locationLng", 0.0);
      findViewById(R.id.mapshowrow).setVisibility(View.VISIBLE);
    }

    if (intent.getBooleanExtra("hasDeviations", false)) { 
      findViewById(R.id.deviationsRow).setVisibility(View.VISIBLE);
    }

    if (intent.getStringExtra("url") != null) {
      url = intent.getStringExtra("url");
      View urlLine = findViewById(R.id.urlbar);
      urlLine.setVisibility(View.VISIBLE);
      String text = getString(R.string.urlopen);
      ((TextView)findViewById(R.id.urlText)).setText(text);
    }

    if (intent.hasExtra("title")) {
      setTitle(intent.getStringExtra("title"));
    }

    if (intent.getBooleanExtra("locked", false)) {
      View closeToMeView = (View)findViewById(R.id.closetome);
      closeToMeView.setVisibility(View.VISIBLE);
      TextView tv = (TextView)findViewById(R.id.tempText);
      tv.setText(R.string.temporaryUnlock);
      locked = true;
    }
  }

  private boolean isTime() {
    return System.currentTimeMillis() > (this.resumeTime + 700);
  }

  public void openURL(View target) {
    if (isTime() && url != null) {
      Intent browserIntent = new Intent("android.intent.action.VIEW", Uri.parse(url));
      browserIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
      startActivity(browserIntent);
    }
  }

  public void showDeviations(View target) {
    if (isTime()) {
      DeviationMessageFilter.showDeviations(this, widgetId, widgetLocationIndex);
    }
  }

  public static int EXPIRE_TIME = 20*60*1000;

  @Override
  protected void onActivityResult(int requestCode, int resultCode, Intent data) {
    if (requestCode == CLOSECONFIG_REQUEST && resultCode == RESULT_OK) {
      String name = data.getStringExtra("stationName");
      String dep = data.getStringExtra("departure");
      String sid = data.getStringExtra("sid");
      int metroIndex = data.getIntExtra("metroIndex", -1);
      getConfig().setTemporaryData(PreferenceManager.getDefaultSharedPreferences(getBaseContext()), name, 
          dep, metroIndex, System.currentTimeMillis() + EXPIRE_TIME, sid);
      finish();
    }
  }

  public void closeToMeClick(View target) {
    if (isTime()) {
      if (!locked) {
        Intent i = new Intent().setClass(this, CloseConfig.class);
        i.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId);
        i.putExtra("lat", lat);
        i.putExtra("lng", lng);
        setVisible(false);
        startActivityForResult(i, CLOSECONFIG_REQUEST);
      } else {
        SharedPreferences settings = PreferenceManager.getDefaultSharedPreferences(getBaseContext());
        getConfig().unlockTemp(settings);
        finish();
      }
    }
  }
  
  public void showSettings(View target) {
    if (isTime()) {
      Intent i = new Intent().setClass(this, TabSettingsHost.class);
      i.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId);
      i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK );
      i.setAction(this.getClass().getPackage().toString()+this.getClass().toString());
      TabSettingsHost.setConfig(getConfig());
      startActivity(i);
    }
  }

  public static void toCommunityPage(Context context) {
    String streamUrl = "https://plus.google.com/communities/115624354906222791380";
    Intent browserIntent = new Intent("android.intent.action.VIEW", Uri.parse(streamUrl));
    browserIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
    context.startActivity(browserIntent);
  }

  public void reportProblem(View target) {
    if (isTime()) {
      toCommunityPage(this);
    }
  }

  private void mailProblem() {
    Intent i = new Intent(Intent.ACTION_SEND);
    i.setType("message/rfc822");
    i.putExtra(Intent.EXTRA_EMAIL, new String[]{"erik.ovelius@gmail.com"});  
    i.putExtra(Intent.EXTRA_SUBJECT,"SL Realtid: Feedback för hållplats " + locationName +
        " ("+getConfig().getLocationSite(widgetLocationIndex)+")");  

    StringBuilder b = new StringBuilder("Felsökningsinfo: ");
    HashMap<String,String> data = new HashMap<String,String>();
    getConfig().sendMessage(data, widgetId, widgetLocationIndex);

    for(String k : data.keySet()) {
      b.append(k);
      b.append(":"); 
      b.append(data.get(k).toString());
      b.append("\n");
    }
    b.append("\nBeskriv ditt problem:\n\n");
    i.putExtra(Intent.EXTRA_TEXT,b.toString());  
    startActivity(Intent.createChooser(i, ""));      
  }

  public void showOnMap(View target) {
    if (isTime()) {
      String name = android.net.Uri.encode(locationName);
      String url = "http://maps.google.com/maps?q="+locationLat+","+locationLng+"%20("+name+")";          
      Intent map = new Intent("android.intent.action.VIEW", Uri.parse(url));
      map.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
      startActivity(map);
    }
  }

  @Override
  protected void onResume() {
    super.onResume();
    resumeTime = System.currentTimeMillis();
  }

  public WidgetConfiguration getConfig() {
    return service.getWidgetConfiguration(widgetId);
  }

}
