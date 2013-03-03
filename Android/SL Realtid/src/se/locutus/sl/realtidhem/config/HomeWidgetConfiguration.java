package se.locutus.sl.realtidhem.config;

import java.util.HashMap;

import org.json.JSONException;
import org.json.JSONObject;

import se.locutus.sl.realtidhem.R;
import se.locutus.sl.realtidhem.popups.CloseConfig;
import se.locutus.sl.realtidhem.popups.HomeContextActivity;
import se.locutus.sl.realtidhem.service.UpdateService;

import android.appwidget.AppWidgetManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.location.Location;
import android.preference.PreferenceManager;



public class HomeWidgetConfiguration extends WidgetConfiguration{

  public static int MIN_ACCURACY = 1000;
  
  public String getStopName() {
    return stopName;
  }

  private boolean lock;
  
  private double stopLat, stopLng;
  private float accuracy;
  private String stopName; 
  private String depTime;
  
  private long from = -1;
  private long expires = 0;
  
  
  private long manualFrom = 0;
  
  private float walkD;
  private float subD;
  
  private String infoText = null;
  
  public long getFrom() {
    return from;
  }

  public HomeWidgetConfiguration(SharedPreferences settings, int id, UpdateService service) {
    super(settings, id, service);

    this.stopName = settings.getString("stopName"+id, null);
    this.depTime = settings.getString("depTime"+id, null);
    this.expires = settings.getLong("expires"+id, 0);
    this.walkD = Float.parseFloat(settings.getString("walkD", "700.0"));
    this.subD = Float.parseFloat(settings.getString("subD", "400.0"));
    this.from = settings.getLong("from"+id, 0);
    MIN_ACCURACY = Integer.parseInt(settings.getString("accD", "1000"));
    this.lock = stopName != null;
    this.widgetSize =  WIDGET_SIZE_NORMAL;
  }

 @Override
  public void sendMessage(HashMap<String, String> params, int widgetId, int stopIndex) {
    params.put("sid", String.valueOf(locations[0].sid));
    params.put("lat", String.valueOf(lat));
    params.put("lng", String.valueOf(lng));
    params.put("subD", String.valueOf(subD));
    params.put("walkD", String.valueOf(walkD));

    if(accuracy != 0.0) {
      params.put("acc", String.valueOf(accuracy));
    }
    params.put("a", String.valueOf(UpdateService.API_VERSION));
    if( this.manualFrom != 0 && !lock ) {
      params.put("from", String.valueOf(manualFrom));
    }
    if( this.lock && this.from != 0 && (expires == 0 || expires > System.currentTimeMillis()) ) {
      params.put("from", String.valueOf(from));
      if( depTime != null) {
        params.put("t", depTime);
      }
    } else {
      if( lock ) {
        manualFrom = 0;
        from = 0;
      }
      lock = false;  
    }
  }

  @Override
  public String getName() {
    if (infoText != null)
      return infoText;
    if (locationDistance != 0)
      return locations[0].stationName+" ("+this.locationDistance+"m)";

    return locations[0].stationName;
  }

  public void setManualFrom(long from) {
    this.manualFrom = from;
    this.lastUpdate = 0;
  }

  public void lock() {
    SharedPreferences settings =PreferenceManager.getDefaultSharedPreferences(ctx); 
    SharedPreferences.Editor edit = settings.edit();
    
    edit.putString("stopName"+this.getID(), this.stopName);
    edit.putString("depTime"+this.getID(), this.depTime);
    edit.putLong("expires"+this.getID(), this.expires);
    edit.putLong("from"+this.getID(), this.from);
    
    edit.commit();
    
    this.lock = true;
  }

  public void unlock() {
    
    SharedPreferences settings =PreferenceManager.getDefaultSharedPreferences(ctx); 
    SharedPreferences.Editor edit = settings.edit();

    from = 0;
    this.manualFrom = 0;
    
    edit.remove("stopName"+this.getID());
    edit.remove("depTime"+this.getID());
    edit.remove("expires"+this.getID());
    edit.remove("from"+this.getID());
  
    
    this.setDataAge(UpdateService.STALE_TIMEOUT);
    
    edit.commit();
    
    this.lock = false;
  }
  
  public boolean isLocked() {
    return this.lock;
  }
  
  
  @Override
  public void parseMessage(JSONObject j, int widgetId,int stopIndex, UpdateService service) throws JSONException {
    super.parseMessage(j, widgetId, stopIndex, service);
    if( j.has("from") )
      this.from = j.getLong("from");
    if( j.has("lat")) {
      this.stopLat = j.getDouble("lat");
      this.stopLng = j.getDouble("lng");
      if(!this.lock) {
        this.stopName = j.getJSONArray("nameSplit").get(0).toString();
        this.depTime =  android.net.Uri.encode(j.getString("min")); 
        //Log.e("sl widget","Got deptime:"+depTime);
      }
    }
    if( j.has("expires")) {
      this.expires = j.getLong("expires");
    }
    if( j.has("resetTrip")) {
      this.unlock();
    }
    if (j.has("infoText")){
      infoText = j.getString("infoText");
    } else {
      infoText = null;
    }
  }

  public boolean hasStop() {
    return this.stopName != null;
  }
  
  public double getStopLat() {
    return stopLat;
  }

  public double getStopLng() {
    return stopLng;
  }

  @Override
  public boolean isBall() {
    return false;
  }

  @Override
  public Intent getConfigurationIntent(Context ctx) {
    Intent i = new Intent(ctx, HomeContextActivity.class); // Configuration.class
    i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
    HomeContextActivity.setConfig(this);
    return i;
  }

  public boolean badAccuracy() {
     return this.accuracy > MIN_ACCURACY;
  }

  @Override
  public boolean clicked(long time) {
    if( this.manualFrom==0 && !this.lock && this.badAccuracy()) {
      Intent i = new Intent(ctx, CloseConfig.class); // Configuration.class
      i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
      i.putExtra("stopOnly", true);
      i.putExtra("sendServiceIntent", true);
      i.putExtra("lat", lat);
      i.putExtra("lng", lng);
      i.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,id);
      ctx.startActivity(i);
      return false;
    }
    lastClick = time;
    return true;
  }

  @Override
  public boolean hasMultipleLocations() {
    return true;
  }
  
  @Override
  public boolean isAutomatiSelection() {
    return true;
  }
  
  @Override
  public boolean isRightSelect() {
    return false;
  }

  @Override
  public boolean isLeftSelect() {
    return false;
  }

  @Override
  public boolean needUpdate(long time) {
     return lock && (time-lastUpdate > (UpdateService.UPDATE_TIMEOUT-dataAge));
  }

  @Override
  public void feedPostion(double la, double ln,float accuracy, long time) {
    this.lat = la;
    this.lng = ln;
    this.accuracy = accuracy;
    this.lastLocationUpdate = time;
    if( this.manualFrom != 0 && !this.lock && this.stopLat != 0.0) {
      float[] distance = new float[1];
      Location.distanceBetween(la, ln, this.stopLat, this.stopLng, distance);
      if( distance[0] > (Math.max(accuracy/2,200.0f)+walkD*3) ){
        this.manualFrom = 0;
      }
    }
  }

  public double getLat() {
    return lat;
  }

  public double getLng() {
    return lng;
  }

  public float getAccuracy() {
    return accuracy;
  }
}
