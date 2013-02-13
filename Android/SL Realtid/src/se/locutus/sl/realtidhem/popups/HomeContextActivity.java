package se.locutus.sl.realtidhem.popups;

import se.locutus.sl.realtidhem.R;
import se.locutus.sl.realtidhem.activity.HomeTabsSettings;
import se.locutus.sl.realtidhem.config.HomeWidgetConfiguration;
import se.locutus.sl.realtidhem.service.UpdateService;
import se.locutus.sl.realtidhem.util.AlertBoxHelper;

import android.app.Activity;
import android.appwidget.AppWidgetManager;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.CheckBox;


public class HomeContextActivity extends Activity {

  private CheckBox lockCheck;
  private long resumeTime;
  
  @Override
  protected void onCreate(Bundle savedInstanceState) {
    super.onCreate(savedInstanceState);
    this.setContentView(R.layout.homedialog);
    lockCheck = (CheckBox)findViewById(R.id.checkTrip);
    
    UpdateService service = UpdateService.getInstance();
    if (service == null) {
      finish(); return;
    }
    String msg = service.getIdleTextMessage();
    if( msg != null)
      this.setTitle(msg);
  }

  private boolean isTime() {
    return System.currentTimeMillis() > (this.resumeTime + 700);
  }
  

  @Override
  protected void onPause() {
    super.onPause();
    if( lockCheck.isChecked()) {
      config.lock();
      config.setDataAge(UpdateService.STALE_TIMEOUT);
      
    } else {
      config.unlock();
      config.setDataAge(UpdateService.STALE_TIMEOUT);
    }
  }

  public void okClick(View target) {
    
    if( this.isTime())    
      this.finish();
  }
  
  public void showSettings(View target) {
    if( this.isTime()) {    
       Intent intent = new Intent().setClass(this, HomeTabsSettings.class);
       intent.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,  config.getID());
       this.startActivity(intent);
    }
  }
  
  
  public void checkClick(View target) {
    
    if( !this.isTime()) {
      lockCheck.setChecked(false);
      return;
    }
    if(lockCheck.isChecked() ) {
      AlertBoxHelper.displayOnTimeAlertBox(this, 0, R.string.travelhelper);
    } 
  }
  
  public void reportProblem(View target) {
     Intent i = new Intent(Intent.ACTION_SEND);  
       i.setType("message/rfc822") ; // use from live device
       i.putExtra(Intent.EXTRA_EMAIL, new String[]{"erik.ovelius@gmail.com"});  
       i.putExtra(Intent.EXTRA_SUBJECT,"SL Realtid: Ta mig hem från "+config.getLat()+" "+config.getLng());  
          
       StringBuilder b = new StringBuilder("Tidsstämpel: ");
       b.append(System.currentTimeMillis());
       b.append("\nNoggranhet i position:"+config.getAccuracy());       
       b.append("\nTill:"+config.getLocationSite(0));
       
       if( config.hasStop()) {
         b.append("\nVald hållplats:"+config.getFrom());
       }
       
       b.append("\nSkriv din feedback:\n");
       i.putExtra(Intent.EXTRA_TEXT,b.toString());  
       startActivity(Intent.createChooser(i, ""));
  }
  
  public void showOnMap(View target) {
    if( config.hasStop() &&  this.isTime()  ) {
      double lat = config.getStopLat();
      double lng = config.getStopLng();
      String name = android.net.Uri.encode(config.getStopName());
      String url = "http://maps.google.com/maps?q="+lat+","+lng+"%20("+name+")";          
      Intent map = new Intent("android.intent.action.VIEW", Uri.parse(url));
      map.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
      startActivity(map);
    }
  }
  
  @Override
  protected void onResume() {
    super.onResume();
    
    this.resumeTime = System.currentTimeMillis();
    
    if (config.hasStop()) {    
      lockCheck.setText(this.getResources().getString(R.string.lockTrip)+" "+config.getStopName());
      lockCheck.setChecked(config.isLocked());
    } else {
      lockCheck.setText(this.getResources().getString(R.string.lockTrip)+" ej tillgänglig");
      lockCheck.setChecked(false);
    }
  }

  private static HomeWidgetConfiguration config;
  public static void setConfig(HomeWidgetConfiguration c) {
    config = c;
  }
}
