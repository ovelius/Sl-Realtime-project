package se.locutus.sl.realtidhem.config;


import java.util.HashMap;
import java.util.Map;
import org.json.JSONException;
import org.json.JSONObject;

import se.locutus.sl.realtidhem.R;
import se.locutus.sl.realtidhem.RPCLocal;
import se.locutus.sl.realtidhem.SLLocationListener;
import se.locutus.sl.realtidhem.R.array;
import se.locutus.sl.realtidhem.R.id;
import se.locutus.sl.realtidhem.R.layout;
import se.locutus.sl.realtidhem.R.string;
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
import android.util.Log;
import android.widget.RemoteViews;
import android.widget.Toast;

public class WidgetConfiguration implements RPCLocal{
  
  public static final int WIDGET_SIZE_NORMAL = 0x0;
  public static final int WIDGET_SIZE_SMALL = 0x1;
  public static final int WIDGET_SIZE_BALL = 0x2;

  class LocationMapping {
    int sindex;
    int windex;
    int type;
    String sid;
    String dep;
    int themeIndex;
    String stationName;

    double lat;
    double lng;

    int textColor;
  }
  protected LocationMapping[] locations;
  
  private int bestLocationIndex;
  public int id;
  private int widgetSize;
  
  protected int locationDistance;
  
  protected long lastLocationUpdate;
  protected long lastUpdate;
  protected long lastClick;
  protected int dataAge;
  
  private boolean showDistance = true;
  private boolean automaticSelection = true;
  private boolean rightSelect = true;
  private boolean leftSelect = true;
  protected boolean tts = false;
  public boolean headSetMode = false;
  
  private boolean minimizeText = false;

  protected double lat,lng;
  
  
  private String tempName;
  private String tempSid; 
  private long tempExpires;
  private int tempSubIndex;
  private String tempDep;
  
  
  protected Context ctx;
  private int useSeconds;
  private boolean positionError = false;
  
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
    this.tts = settings.getBoolean("tts"+id, false);
    this.widgetSize = settings.getInt("widgetSize"+id, WIDGET_SIZE_NORMAL);
    this.listPreference = ctx.getResources().getStringArray(R.array.transportTypes);

    this.minimizeText = settings.getBoolean("minlength"+id, isSmallFormat());

    tempSid = settings.getString("tempSid", null);
    tempExpires = settings.getLong("tempExpires", 0);
    tempName = settings.getString("tempName", null);
    tempSubIndex = settings.getInt("tempSubIndex", 0);
    tempDep = settings.getString("tempDep",null);
  }
  
  public void reconfigure(SharedPreferences settings){
    boolean useShortNames = settings.getBoolean("shortNames", true);
    
    bestLocationIndex = 0;
    int stops = settings.getInt("stopCount"+id,1);
    locations = new LocationMapping[stops];
    locations[0] = new LocationMapping();
    locations[0].sindex= settings.getInt("sindex"+id, 0);
    locations[0].windex=  settings.getInt("windex"+id,0);
    locations[0].sid=  settings.getString("sid"+id,"");  
    locations[0].themeIndex = settings.getInt("theme"+id, 1);
    locations[0].type = settings.getInt("ttype"+id, 0);
    locations[0].dep = settings.getString("dep"+id, "");
    if(locations[0].dep.contains("&")) {
      locations[0].dep = ContentExtractors.parseDepsFromLegacyFormat(locations[0].dep);
    }
    locations[0].textColor = settings.getInt("textColor"+id, -1);
    String sname = null;
    if( settings.contains("stationName"+id))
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
        locations[i].windex=  settings.getInt("windex"+i+"_"+id,0);
        locations[i].sid=  settings.getString("sid"+i+"_"+id,"");  
        locations[i].themeIndex = locations[0].themeIndex; //  settings.getInt("theme"+i+"_"+id, 1);
        locations[i].type = settings.getInt("ttype"+i+"_"+id, 0);
        locations[i].dep = settings.getString("dep"+i+"_"+id, "");
        if(locations[i].dep.contains("&")) {
          locations[i].dep = ContentExtractors.parseDepsFromLegacyFormat(locations[i].dep);
        }
        locations[i].textColor = locations[0].textColor; //settings.getInt("textColor"+i+"_"+id, -1);
            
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
  public boolean isPositionError() {
    return positionError;
  }
  
  public boolean isMetro(int index) {
    return this.locations[index].type == ContentExtractors.METRO;
  }

  public void configChanged() {
    lastLocationUpdate = 0;
    lastUpdate = 0;
  }
  
  public int getLocationTextColor(int location) {
    return this.locations[location].textColor;
  }
  
  public int getActiveLocationTextColor() {    
    return this.locations[this.bestLocationIndex].textColor;
  }
  

  
  public void feedPostion(double la, double ln,float accuracy ,long time) {
    this.lat = la;
    this.lng = ln;
    int bLi = -1;
    double bestDistance = Double.MAX_VALUE;
    
    for(int i = 0; i< this.locations.length; i++) {
      double latD = la - locations[i].lat;
      double lngD = (ln - locations[i].lng)*2; //i stockholm bör longtituden vara ungefär dubbelt så stor 
      
      if( locations[i].lat == 0.0 ) {
        positionError = true;
        return;
      }
      
      double d = Math.pow(latD, 2) + Math.pow(lngD, 2);
      
      if( d < bestDistance ) {
        bestDistance = d;
        bLi = i;
      }
      
    }
    
    float[] f = new float[1];
    Location.distanceBetween(la, ln, locations[bLi].lat, locations[bLi].lng, f);
    this.locationDistance = (int)f[0];
    lastLocationUpdate = time;
    if( bestLocationIndex!=bLi){
      this.bestLocationIndex = bLi;
    }
  }
  
  
  public boolean hasIndex(int index) {
    return index+1 <= this.locations.length;
  }
  
  public void translateLocationIndexByOffset(int trans,double la, double ln) {
    this.bestLocationIndex = this.bestLocationIndex + trans;
    if( this.bestLocationIndex < 0 )
      this.bestLocationIndex = locations.length-1;
    if( this.bestLocationIndex >= locations.length )
      this.bestLocationIndex = 0;
    setLocationToIndex(this.bestLocationIndex,la,ln);
  }
  
  public void setLocationToIndex(int index, double la, double ln) {
    this.bestLocationIndex = index;
    lastLocationUpdate = System.currentTimeMillis()+SLLocationListener.SHOWTIME;
    
    if (la != 0.0) {
      float[] f = new float[1];
      Location.distanceBetween(la, ln, locations[index].lat, locations[index].lng, f);
      this.locationDistance = (int)f[0];
    } else {
      this.locationDistance = 0;  
    }
    
    this.lastUpdate = 0;
   /* ctx.refreshViews(id);
    ctx.disableTimer();
    ctx.initTimer(ctx); */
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
  
  public void setTempData(SharedPreferences settings,String name, String dep, 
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
    //FIXME
    //ctx.setStaleMessages(this,(String)ctx.getResources().getText(R.string.clickToUpdate), (String)ctx.getResources().getText(R.string.clickToUpdate),true);
  }
  


  public void sendMessage(HashMap<String, String> params, int widgetId, int stopIndex) {
    
    if( this.tempName != null && (lastUpdate > this.tempExpires || lastClick > this.tempExpires)) {
      this.tempName = null;
    }
    if( tempName == null) {
      params.put("sid", locations[stopIndex].sid);
      
      if( locations[stopIndex].type != ContentExtractors.COMBINED) {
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
    
    if(this.minimizeText) {
      params.put("sm", String.valueOf(widgetSize));
    }
    if( this.useSeconds > 0) {
      params.put("sec", String.valueOf(this.useSeconds));
    }
    if( this.automaticSelection) {
      params.put("lat", String.valueOf(lat));
      params.put("lng", String.valueOf(lng));
    }
    params.put("a", String.valueOf(UpdateService.API_VERSION));

    if( this.tts || this.headSetMode) {
      params.put("tts", "service.getLocale()");
    }
  }
  
  int lastViewIndex = -1;
  
  public RemoteViews getRemoteViews(boolean create){
    RemoteViews v;
    if (create || this.views == null || lastViewIndex != this.bestLocationIndex) {
      if(widgetSize== WIDGET_SIZE_BALL) {
        v = new RemoteViews(ctx.getPackageName(), R.layout.ball_layout);
      } else {
        String mLayoutName = "widgetlayout_t";
        int resID = ctx.getResources().getIdentifier(mLayoutName+locations[this.bestLocationIndex].themeIndex , "layout", ctx.getPackageName());
        v = new RemoteViews(ctx.getPackageName(), resID);
      }
      if (lastViewIndex != this.bestLocationIndex ) {
        this.lastUpdate = 0;
        lastViewIndex = this.bestLocationIndex;
        int textColor = this.locations[this.bestLocationIndex].textColor;

        if (textColor == -1)
          textColor = WidgetSettings.DEFAULTCOLORS[locations[this.bestLocationIndex].themeIndex-1];

        v.setTextColor(R.id.widgetline1, textColor);
        v.setTextColor(R.id.widgetmin, textColor);
        v.setTextColor(R.id.widgettext, textColor);
        v.setTextViewText(R.id.widgettag, this.getName());
      }
      this.views = v;
    }

    return views;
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
  
  public static void deleteWidget(int[] appWidgetIds, Context c) {
    for( int i = 0; i< appWidgetIds.length; i++){
       deleteWidget(appWidgetIds[i], c);
    }

  }
  
  public static final String[] SETTINGKEYS = {"textColor","rightselect","leftselect","autoselect",
    "configurationOK","url","sid","ttype","sindex","windex","wname","sname","dep","stationName","stationRealName",
    "lat","lng","stationCounty","stationShort","widgetSize","tempSid","tempExpires","tempName","minlength","tempSubIndex","tempDep"};
  
   
  public static String getKeyPrefix(int i,int id) {
    if( i == 0)
      return ""+id;
    else
      return i+"_"+id;
  }
  
  public static void deleteWidgetConfiguration(SharedPreferences.Editor edit,SharedPreferences settings, int id ) {
    int stops = settings.getInt("stopCount"+id,1);
  
    for ( int i = 0; i< stops; i++){
      for( String k : SETTINGKEYS) {
        edit.remove(k+getKeyPrefix(i,id));
      }      
    }

    edit.commit();
  }
  
  public static void removeLocationNoStopConfiguration(Context c, int index, int id ) {
    SharedPreferences settings = PreferenceManager.getDefaultSharedPreferences(c);
    SharedPreferences.Editor edit = settings.edit();
    for( String key : SETTINGKEYS) {
      edit.remove(key+getKeyPrefix(index,id));
    }
    edit.commit();
  }
  
  public static void removeLocationConfiguration(Context c, int index, int id ) {
  
    SharedPreferences settings = PreferenceManager.getDefaultSharedPreferences(c);
    SharedPreferences.Editor edit = settings.edit();
    int stops = settings.getInt("stopCount"+id,1);
  
    Log.w("SL WIDGET", "Removing configuration index"+index);
    
    int replaceWith = stops-1;
    
    if( replaceWith == 0) {
      throw new RuntimeException("Cant remove this crap!");
    } else if(replaceWith == index) {
      for( String key : SETTINGKEYS) {
        edit.remove(key+getKeyPrefix(index,id));
      }
    } else {
    //  Log.w("SL WIDGET", "Removing using map "+index);
      Map<String, ?> set = settings.getAll(); 
      for( String key : SETTINGKEYS) {
        Object v = set.get(key+getKeyPrefix(replaceWith,id));
        if( v instanceof Integer) {
          edit.putInt(key+getKeyPrefix(index,id), (Integer)v);
        } else if(v instanceof String) {
          edit.putString(key+getKeyPrefix(index,id), (String)v);
        }
        //Log.w("SL WIDGET", "Replacing "+key+getKeyPrefix(index,id)+" with "+v);
        edit.remove(key+getKeyPrefix(replaceWith,id));
      }
    }
    edit.putInt("stopCount"+id, stops-1);
    edit.commit();
  }

  public Intent getConfigurationIntent(Context ctx) {
    Intent i = new Intent(ctx, RealtimeContextActivity.class);
    i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
    i.putExtra("locationIndex", getLocationIndex());
    i.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id);
    i.putExtra("locationName", getLocationName(getLocationIndex()));
    i.putExtra("locked", isTempLocked());
    if (lat != 0.0) {
      i.putExtra("lat", lat);
      i.putExtra("lng", lng);
    }
    return i;
  }

  @Override
  public void parseMessage(JSONObject j, int widgetId,int stopIndex, UpdateService service)
      throws JSONException {
    if( j.has("tts")) {
      TextToSpeech tts = service.getTtsengine();
      if( tts != null ) {
        if( this.tts || (this.headSetMode && service.headsetOn()))
          tts.speak(j.getString("tts"), TextToSpeech.QUEUE_FLUSH, null);
      }
    }  
    this.dataAge =  (int) (j.getDouble("dataAge")*1000);
  }
  
  public int locationCount() {
    return this.locations.length;
  }
  
  public final String[] listPreference;
  
  public String getListName(int i) {
    StringBuilder b = new StringBuilder(getLocationName(i));
    b.append(" (");
    
    if( locations[i].type == ContentExtractors.COMBINED )
      b.append(listPreference[1]);
    else
      b.append(listPreference[0]);
    b.append(")");
    return b.toString();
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
  }
  
  public boolean useSeconds() {
    return this.useSeconds > 0;
  }
  
  public boolean isTTS() {
    return this.tts;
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
    this.minimizeText = settings.getBoolean("minlength"+id, this.isSmallFormat());
  }
  
  public boolean usesHeadSet() {
    return this.headSetMode;
  }
  
  
  private void putConfig(SharedPreferences.Editor edit, int index, boolean generic){
    String id = generic ? "<id>" : ""+this.id; 
    String key = index == 0 ? id : index+"_"+id;
    
    edit.putInt("sindex"+key, locations[index].sindex);
    edit.putInt("windex"+key, locations[index].windex);
    edit.putString("sid"+key, locations[index].sid);
    
    
    edit.putInt("theme"+key, locations[index].themeIndex);
    edit.putInt("textColor"+key, locations[index].textColor);
  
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
    edit.putBoolean("tts"+id, this.tts);
    edit.putInt("widgetSize"+id, this.widgetSize);
    edit.putBoolean("minlength"+id, this.minimizeText);
    edit.putInt("stopCount"+id, this.locations.length);
    edit.putBoolean("configurationOK"+id, true);
    
    
    int stops = this.locations.length;  
      for( int i = 0; i< stops; i++) {
        putConfig(edit, i, generic);
      }
      
    edit.putBoolean("configurationOK"+id, true);  
      
    edit.commit();

  }

  
  
}
