package se.locutus.sl.realtidhem.config;


import java.util.HashMap;

import org.json.JSONException;
import org.json.JSONObject;

import se.locutus.proto.Messages.RequestData.Builder;
import se.locutus.proto.Messages.RequestType;
import se.locutus.proto.Messages.ResponseData;
import se.locutus.sl.realtidhem.DeviationMessageFilter;
import se.locutus.sl.realtidhem.R;
import se.locutus.sl.realtidhem.RPCLocal;
import se.locutus.sl.realtidhem.SLLocationListener;
import se.locutus.sl.realtidhem.activity.WidgetSettings;
import se.locutus.sl.realtidhem.popups.RealtimeContextActivity;
import se.locutus.sl.realtidhem.service.ServiceThreads;
import se.locutus.sl.realtidhem.service.UpdateService;
import se.locutus.sl.realtidhem.util.ContentExtractors;
import android.appwidget.AppWidgetManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.location.Location;
import android.preference.PreferenceManager;
import android.speech.tts.TextToSpeech;
import android.widget.RemoteViews;
import android.widget.Toast;

public class WidgetConfiguration implements RPCLocal{

  /*public enum WidgetSize {
    NORMAL,
    SMALL,
    BALL,
  }*/
  public static final int WIDGET_SIZE_NORMAL = 0x0;
  public static final int WIDGET_SIZE_SMALL = 0x1;
  public static final int WIDGET_SIZE_BALL = 0x2;

  protected static class LocationMapping {
    int sindex;
    int type;
    String sid;
    String dep;
    String stationName;

    double lat;
    double lng;
  }
  protected LocationMapping[] locations;
  
  private int bestLocationIndex;
  protected int widgetSize;
  
  protected int locationDistance = 0;
  
  protected long lastLocationUpdate;
  protected long lastUpdate;
  protected long lastClick;
  protected int dataAge;

  private boolean showDistance = true;
  private boolean automaticSelection = true;
  private boolean rightSelect = true;
  private boolean leftSelect = true;
  protected String ttsLocale = null;

  private boolean minimizeText = false;
  private int themeIndex = 1;
  private int lastViewIndex = -1;
  int textColor;

  protected double lat,lng;

  private String tempName;
  private String tempSid; 
  private long tempExpires;
  private int tempSubIndex;
  private String tempDep;
  protected final Context ctx;
  protected final int id;
  private final int useSeconds;
  
  /*runtime data*/
  int index;
  public String line2;
  public String line1;
  public String minLine;
  public RemoteViews views;
  public int touchCount = 0;
  public boolean staleMessageSet = false;
  public boolean errorMessageSet = false;
  public long runUpdate = 0;
  public ServiceThreads.SecThread counter;

  public WidgetConfiguration(SharedPreferences settings, int id, Context ctx) {
    line2 = "";
    line1 = "";
    minLine = "";
    this.id = id;
    this.ctx = ctx;
    this.reconfigure(settings);
    this.showDistance = settings.getBoolean("showDistance", true);
    this.useSeconds = settings.getInt("seconds"+id, -1);
    this.automaticSelection = locations.length > 1 &&  settings.getBoolean("autoselect"+id, true);
    this.leftSelect = settings.getBoolean("leftselect"+id, true);
    this.rightSelect = settings.getBoolean("rightselect"+id, true);
    if(settings.getBoolean("tts"+id, false)) {
      this.ttsLocale = settings.getString("locale", "sv");
    }
    this.widgetSize = settings.getInt("widgetSize"+id, WIDGET_SIZE_NORMAL);
    this.minimizeText = settings.getBoolean("minlength"+id, isSmallFormat());

    tempSid = settings.getString("tempSid", null);
    tempExpires = settings.getLong("tempExpires", 0);
    tempName = settings.getString("tempName", null);
    tempSubIndex = settings.getInt("tempSubIndex", 0);
    tempDep = settings.getString("tempDep",null);
  }
  
  public void reconfigure(SharedPreferences settings){
    boolean useShortNames = settings.getBoolean("shortNames", true);
    themeIndex = settings.getInt("theme"+id, 1);
    textColor = settings.getInt("textColor"+id, -1);
    int stops = settings.getInt("stopCount"+id, 1);
    bestLocationIndex = settings.getInt("bestLocationIndex" + id, 0);
    if (bestLocationIndex < 0 || bestLocationIndex >= stops) {
      bestLocationIndex = 0;
    }
    locations = new LocationMapping[stops];
    locations[0] = new LocationMapping();
    locations[0].sindex= settings.getInt("sindex"+id, 0);
    locations[0].sid=  settings.getString("sid"+id,"");  
    locations[0].type = settings.getInt("ttype"+id, 0);
    locations[0].dep = settings.getString("dep"+id, "");
    if(locations[0].dep.contains("&")) {
      locations[0].dep = ContentExtractors.parseDepsFromLegacyFormat(locations[0].dep);
    }
    String sname = null;
    if (settings.contains("stationName"+id))
        sname = settings.getString("stationName"+id, "Trasig widget");
    else
        sname = settings.getString("sname"+id,"Trasig widget");

    if( useShortNames )
      locations[0].stationName = ContentExtractors.getShortName(sname);
    else
      locations[0].stationName = sname;
    
    
    locations[0].lat =  Double.parseDouble(settings.getString("lat"+id, "0.0"));
    locations[0].lng =  Double.parseDouble(settings.getString("lng"+id, "0.0"));
    
    if( stops > 1) {    
      for( int i = 1; i< stops; i++) {
        locations[i] = new LocationMapping();
        locations[i].sindex= settings.getInt("sindex"+i+"_"+id, 0);
        locations[i].sid=  settings.getString("sid"+i+"_"+id,"");  
        locations[i].type = settings.getInt("ttype"+i+"_"+id, 0);
        locations[i].dep = settings.getString("dep"+i+"_"+id, "");
        if(locations[i].dep.contains("&")) {
          locations[i].dep = ContentExtractors.parseDepsFromLegacyFormat(locations[i].dep);
        }
        String latKey = i+"_"+id;
        locations[i].lat =  Double.parseDouble(settings.getString("lat"+latKey, "0.0"));
        locations[i].lng =  Double.parseDouble(settings.getString("lng"+i+"_"+id, "0.0"));

        if( settings.contains("stationName"+i+"_"+id))
            sname = settings.getString("stationName"+i+"_"+id,"Knas");
        else
            sname = settings.getString("sname"+i+"_"+id,"Knas");
        
        if( useShortNames )
          locations[i].stationName = ContentExtractors.getShortName(sname);
        else
          locations[i].stationName = sname;
      }  
    }
    lastUpdate = 0;
    lastViewIndex = -1;
  }

  public String getKey(int stopIndex) {
    return stopIndex == 0 ? String.valueOf(id) : stopIndex+"_"+id;
  }

  public boolean isBall() {
    return widgetSize == WIDGET_SIZE_BALL;
  }
  
  public boolean isSmall() {
    return widgetSize == WIDGET_SIZE_BALL || widgetSize == WIDGET_SIZE_SMALL;
  }
  
  public boolean isAutomatiSelection() {
    return this.automaticSelection;
  }
  
  public boolean isRightSelect() {
    return rightSelect;
  }

  public boolean isLeftSelect() {
    return leftSelect;
  }
  
  public boolean widgetExists() {
    return this.ctx != null;
  }
  
  public boolean isMetro(int index) {
    return this.locations[index].type == ContentExtractors.METRO;
  }

  public void configChanged() {
    lastLocationUpdate = 0;
    lastUpdate = 0;
  }

  public int getTextColor() {
    return textColor;
  }

  public void feedPostion(double lat, double lng, float accuracy, long time) {
    this.lat = lat;
    this.lng = lng;
    int closestLocationIndex = -1;
    double bestDistance = Double.MAX_VALUE;

    for (int i = 0; i< this.locations.length; i++) {
      // I stockholm bör longtituden vara ungefär dubbelt så stor
      double latD = lat - locations[i].lat;
      double lngD = (lng - locations[i].lng)*2;  
      double d = Math.pow(latD, 2) + Math.pow(lngD, 2);
      if (d < bestDistance) {
        bestDistance = d;
        closestLocationIndex = i;
      }
    }

    float[] f = new float[1];
    Location.distanceBetween(lat, lng, locations[closestLocationIndex].lat, 
        locations[closestLocationIndex].lng, f);
    this.locationDistance = (int)f[0];
    lastLocationUpdate = time;
    if (bestLocationIndex!=closestLocationIndex) {
      bestLocationIndex = closestLocationIndex;
    }
  }

  public boolean hasIndex(int index) {
   return index+1 <= this.locations.length;
  }

  public void translateLocationIndexByOffset(Context context, int trans, double la, double ln) {
    this.bestLocationIndex = this.bestLocationIndex + trans;
    if (this.bestLocationIndex < 0)
      this.bestLocationIndex = locations.length-1;
    if (this.bestLocationIndex >= locations.length)
      this.bestLocationIndex = 0;
    SharedPreferences settings = PreferenceManager.getDefaultSharedPreferences(context);
    settings.edit().putInt("bestLocationIndex" + id, bestLocationIndex).commit();
    setLocationToIndex(this.bestLocationIndex, la, ln);
  }

  public void setLocationToIndex(int index, double la, double ln) {
    this.bestLocationIndex = index;
    lastLocationUpdate = System.currentTimeMillis() + UpdateService.TEMPORARY_LOCK_TIME;

    if (la != 0.0) {
      float[] f = new float[1];
      Location.distanceBetween(la, ln, locations[index].lat, locations[index].lng, f);
      this.locationDistance = (int)f[0];
    } else {
      this.locationDistance = 0;
    }

    lastUpdate = 0;
  }

  public int getLocationIndex() {
    return this.bestLocationIndex;
  }

  public boolean hasService() {
    return ctx != null;
  }

  public boolean clicked(long time) {
    if( widgetSize == WIDGET_SIZE_BALL && time-lastClick > UpdateService.CLICK_DELAY ) {
      Toast.makeText(ctx, this.getName(), Toast.LENGTH_SHORT).show();
    }
    lastClick = time;
    return true;
  }

  public void setTemporaryData(SharedPreferences settings,String name, String dep, 
      int subIndex, long expires, String sid) {
    this.tempDep = dep;
    this.tempSubIndex = subIndex;
    this.tempSid = sid;
    this.tempExpires = expires;

    SharedPreferences.Editor edit = settings.edit();
    edit.putLong("tempExpires", this.tempExpires);
    edit.putString("tempSid", tempSid);
    edit.putInt("tempSubIndex", tempSubIndex);
    edit.putString("tempDep", tempDep);
    edit.putString("tempName", name);
    edit.commit();
    setDataAge(UpdateService.STALE_TIMEOUT);

    this.tempName = name;
  }

  @Override
  public void sendMessage(Builder builder, int widgetId, int stopIndex) {
    if (tempName != null && (lastUpdate > this.tempExpires || lastClick > this.tempExpires)) {
      this.tempName = null;
    }

    if (tempName == null) {
      builder.setSiteId(Long.parseLong(locations[stopIndex].sid));
      if (locations[stopIndex].type != ContentExtractors.COMBINED) {
        builder.setRequestType(RequestType.METRO);
        builder.setMetroIndex(locations[stopIndex].sindex);
      } else {
        builder.setRequestType(RequestType.DEPARTURES);
        builder.setDepartures(android.net.Uri.decode(locations[stopIndex].dep));
      }
    } else {
      builder.setSiteId(Long.parseLong(tempSid));
      if (tempDep != null) {
        builder.setRequestType(RequestType.DEPARTURES);
        builder.setDepartures(android.net.Uri.decode(tempDep));
      } else {
        builder.setRequestType(RequestType.METRO);
        builder.setMetroIndex(tempSubIndex);
      }
    }

    if(minimizeText) {
      builder.setShortFormat(true);
    }
    if (useSeconds > 0) {
      builder.setSecondsCutoff(useSeconds);
    }
    if (ttsLocale != null) {
      builder.setTextToSpeachLanguage(ttsLocale);
    }
  }

  @Override
  public void sendMessage(HashMap<String, String> params, int widgetId, int stopIndex) {

    if (tempName != null && (lastUpdate > this.tempExpires || lastClick > this.tempExpires)) {
      this.tempName = null;
    }
    if (tempName == null) {
      params.put("sid", locations[stopIndex].sid);
      if (locations[stopIndex].type != ContentExtractors.COMBINED) {
        params.put("i",String.valueOf(locations[stopIndex].sindex));
      } else {
        params.put("d", locations[stopIndex].dep);
      }
      params.put("t", String.valueOf(locations[stopIndex].type));
    } else {
      params.put("sid", tempSid);
      if( this.tempDep != null) {
        params.put("d", tempDep);
        params.put("t", String.valueOf(ContentExtractors.COMBINED));
      } else {
        params.put("t", String.valueOf(ContentExtractors.METRO));
        params.put("i", String.valueOf(tempSubIndex));
      }
    }

    if(minimizeText) {
      params.put("sm", String.valueOf(widgetSize));
    }
    if (useSeconds > 0) {
      params.put("sec", String.valueOf(this.useSeconds));
    }
    if (automaticSelection) {
      params.put("lat", String.valueOf(lat));
      params.put("lng", String.valueOf(lng));
    }
    params.put("a", String.valueOf(UpdateService.API_VERSION));

    if (ttsLocale != null) {
      params.put("tts", ttsLocale);
    }
  }


  @Override
  public void parseMessage(JSONObject j, int widgetId,int stopIndex, UpdateService service)
      throws JSONException {
    if (j.has("tts")) {
      TextToSpeech tts = service.getTtsengine();
      if (tts != null ) {
        if (this.ttsLocale != null)
          tts.speak(j.getString("tts"), TextToSpeech.QUEUE_FLUSH, null);
      }
    }
    dataAge =  (int) (j.getDouble("dataAge")*1000);
    line1 = j.getString("line1");
    line2 = j.getString("line2");
    minLine = j.getString("min");
    if (j.has("secs") && useSeconds()) {
      ServiceThreads.SecThread currentCounter = counter;
      if (currentCounter != null) { 
        counter.setRunning(false);
      }
      int secs = ContentExtractors.toSeconds(j.getString("secs"));
      counter = new ServiceThreads.SecThread(service.getAppWidgetManager(), this, secs, service);
    } else {
      minLine = j.getString("min");
    }
  }

  @Override
  public void parseMessage(ResponseData response, int widgetId, int stopIndex,
      UpdateService service) {
    minLine = response.getMinutes();
    line1 = response.getLine1();
    line2 = response.getLine2();
    dataAge = 0;
    if (response.hasSeconds() && useSeconds()) {
      ServiceThreads.SecThread currentCounter = counter;
      if (currentCounter != null) { 
        counter.setRunning(false);
      }
      counter = new ServiceThreads.SecThread(service.getAppWidgetManager(), 
          this, response.getSeconds(), service);
    }
    // FIXME add support for all fields.
  }

  public RemoteViews getNewRemoteViews() {
    RemoteViews v;
    if (widgetSize == WIDGET_SIZE_BALL) {
      v = new RemoteViews(ctx.getPackageName(), R.layout.ball_layout);
    } else {
      String mLayoutName = "widgetlayout_t";
      int resID = ctx.getResources().getIdentifier(mLayoutName + themeIndex , "layout", ctx.getPackageName());
      v = new RemoteViews(ctx.getPackageName(), resID);
    }
    if (lastViewIndex != this.bestLocationIndex ) {
      this.lastUpdate = 0;
      lastViewIndex = bestLocationIndex;
      if (textColor == -1)
        textColor = WidgetSettings.DEFAULTCOLORS[themeIndex-1];

      v.setTextColor(R.id.widgetline1, textColor);
      v.setTextColor(R.id.widgetmin, textColor);
      v.setTextColor(R.id.widgettext, textColor);
      v.setTextViewText(R.id.widgettag, this.getName());
    }
    return v;
  }

  public RemoteViews getRemoteViews(){
    if (views == null || lastViewIndex != this.bestLocationIndex) {
      this.views = getNewRemoteViews();
    }
    return views;
  }

  public Intent getConfigurationIntent(Context ctx) {
    int locationIndex = bestLocationIndex;
    Intent i = new Intent(ctx, RealtimeContextActivity.class);
    i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
    i.putExtra("locationIndex", locationIndex);
    i.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id);
    i.putExtra("locationName", getLocationName(locationIndex));
    i.putExtra("locked", isTempLocked());
    i.putExtra("hasDeviations", DeviationMessageFilter.hasDeviations(id, locationIndex));
    if (lat != 0.0) {
      i.putExtra("lat", lat);
      i.putExtra("lng", lng);
    }
    if (locations[locationIndex].lat != 0.0) {
      i.putExtra("locationLat", locations[locationIndex].lat);
      i.putExtra("locationLng", locations[locationIndex].lng);
    }
    return i;
  }

  public int locationCount() {
    return this.locations.length;
  }

  public String getLocationName(int i) {
    return this.locations[i].stationName;
  }

  public String getLocationSite(int i) {
    return this.locations[i].sid;
  }
  
  
  public int getLocationType(int i) {
    return this.locations[i].type;
  }
  
  public boolean hasMultipleLocations() {
    return this.locations.length > 1;
  }

  public String getName() {
    if (this.tempName != null)
      return this.tempName;
    else if (showDistance &&  locationDistance != 0)
      return locations[bestLocationIndex].stationName+" ("+this.locationDistance+"m)";
    else
      return locations[bestLocationIndex].stationName;
  }
  
  public int getID() {
    return id;
  }
  
  public int getWidgetSize() {
    return widgetSize;
  }

  public int getWidgetType() {
    return locations[bestLocationIndex].type;
  }
  

  public void setDataAge(int dataAge) {
    this.dataAge = dataAge;
  }
  
  public void updated(){
    lastUpdate = System.currentTimeMillis();
    errorMessageSet = false;
    staleMessageSet = false;
  }
  
  public boolean useSeconds() {
    return this.useSeconds > 0;
  }

  public boolean isSmallFormat() {
    return this.widgetSize > 0;
  }
  
  public boolean locationIsStale() {
    return  lat == 0.0 || System.currentTimeMillis() > lastLocationUpdate+(SLLocationListener.STALETIME*2); 
  }
  
   public long lastLocationUpdate() {
      return lastLocationUpdate;
    }
   
   public double getLocationLat(int index) {
     return this.locations[index].lat;
   }
   
   public double getLocationLng(int index) {
     return this.locations[index].lng;
   }
   
   
   public boolean isFurtherThan(int distance) {
     return this.locationDistance > distance;
   }
  
  public boolean isStale(long time) {
     return time-lastUpdate > (UpdateService.STALE_TIMEOUT-dataAge) ;  
  }
  
  public boolean isSecondStale(long time) {
     return time-lastUpdate > (UpdateService.STALE_SECONDS-dataAge) ;  
  }
  
  public boolean needUpdate(long time) {
     return time-lastUpdate > (UpdateService.UPDATE_TIMEOUT-dataAge) ;
  }
  
  public boolean isFastClick(long time) {
    return (time-lastClick) < UpdateService.CLICK_DELAY;
  }
  

  public boolean isTempLocked() {
    return this.tempName != null;
  }

  public void unlockTemp(SharedPreferences settings){
    SharedPreferences.Editor edit = settings.edit();
    edit.putString("tempName", null);
    edit.commit();
    this.dataAge = UpdateService.STALE_TIMEOUT;
    this.tempName = null;
    //FIXME
    //ctx.setStaleMessages(this,(String)ctx.getResources().getText(R.string.clickToUpdate), (String)ctx.getResources().getText(R.string.clickToUpdate),true);
  }

  public void setWidgetSize(int widgetSize, SharedPreferences settings) {
    this.widgetSize = widgetSize;
    if (widgetSize == WIDGET_SIZE_SMALL)
      this.textColor = -1;
    this.minimizeText = settings.getBoolean("minlength"+id, this.isSmallFormat());
  }

  private void putConfig(SharedPreferences.Editor edit, int index, boolean generic){
    String id = generic ? "<id>" : ""+this.id; 
    String key = index == 0 ? id : index+"_"+id;

    edit.putInt("sindex"+key, locations[index].sindex);
    edit.putString("sid"+key, locations[index].sid);

    edit.putInt("theme"+key, themeIndex);
    edit.putInt("textColor"+key, textColor);
  
    edit.putInt("ttype"+key, locations[index].type);
    edit.putString("dep"+key, locations[index].dep);
         
    edit.putString("stationName"+key, locations[index].stationName);
    edit.putString("lat"+key, ""+locations[index].lat);
    edit.putString("lng"+key, ""+locations[index].lng);    
  }
  
  public void saveTo(SharedPreferences settings, boolean generic) {
    String id = generic ? "<id>" : ""+this.id;
    SharedPreferences.Editor edit = settings.edit();
    edit.putBoolean("showDistance"+id, this.showDistance);
    edit.putInt("seconds"+id, this.useSeconds);
    edit.putBoolean("autoselect"+id, this.automaticSelection);
    edit.putBoolean("leftselect"+id, this.leftSelect);
    edit.putBoolean("rightselect"+id, this.rightSelect);
    edit.putInt("widgetSize"+id, this.widgetSize);
    edit.putBoolean("minlength"+id, this.minimizeText);
    edit.putInt("stopCount"+id, this.locations.length);
    edit.putBoolean("configurationOK"+id, true);

    int stops = this.locations.length;  
    for (int i = 0; i < stops; i++) {
      putConfig(edit, i, generic);
    }
    edit.putBoolean("configurationOK"+id, true);  
    edit.commit();
  }

}
