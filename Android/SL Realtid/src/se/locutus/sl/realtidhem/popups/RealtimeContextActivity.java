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
  private Double lat, lng;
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

    if (intent.hasExtra("hasDeviations")) { 
      findViewById(R.id.deviationsRow).setVisibility(View.VISIBLE);
    }

    if (intent.hasExtra("url")) {
      url = intent.getStringExtra("url");
      View urlLine = findViewById(R.id.urlbar);
      urlLine.setVisibility(View.VISIBLE);
      String text = getString(R.string.urlopen) + "(" + intent.getStringExtra("url") + ")";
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
      getConfig().setTempData(PreferenceManager.getDefaultSharedPreferences(getBaseContext()), name, 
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

  public void reportProblem(View target) {
    if (isTime()) {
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
  }
  
  @SuppressLint("CommitPrefEdits")
  public static void donateWindow(final SharedPreferences settings,
      final Context ctx ) {
    final SharedPreferences.Editor edit = settings.edit();
    if (settings.getBoolean("showDonateHelper", true)) {
      final Dialog dialog = new Dialog(ctx);
      dialog.setContentView(R.layout.donateintro);
      dialog.setTitle(R.string.donateTitle);
      dialog.setCancelable(true);

      Button button = (Button) dialog.findViewById(R.id.Button01);
      button.setOnClickListener(new OnClickListener() {
      @Override
      public void onClick(View v) {
        CheckBox b = (CheckBox)dialog.findViewById(R.id.notagain);
        if(b.isChecked()) {
          edit.putBoolean("showDonateHelper", false);
          edit.commit();
        }
        Intent sendIntent = new Intent(Intent.ACTION_VIEW);         
        sendIntent.setData(Uri.parse("sms:72550"));
        sendIntent.putExtra("sms_body","realtidsms <din text här>");
        sendIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        ctx.startActivity(sendIntent);
        dialog.cancel();
        }
      });
      dialog.show();
    } else {
      Intent sendIntent = new Intent(Intent.ACTION_VIEW);         
      sendIntent.setData(Uri.parse("sms:72550"));
      sendIntent.putExtra("sms_body","realtidsms ");
      sendIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
      ctx.startActivity(sendIntent);
    }
  }

  public void sendDonation(View target) {
    if (isTime()) {
      SharedPreferences settings =PreferenceManager.getDefaultSharedPreferences(getBaseContext());
      donateWindow(settings, this);
    }
  }

  public void showOnMap(View target) {
    if (isTime()) {
      String name = android.net.Uri.encode(locationName);
      String url = "http://maps.google.com/maps?q="+lat+","+lng+"%20("+name+")";          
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
