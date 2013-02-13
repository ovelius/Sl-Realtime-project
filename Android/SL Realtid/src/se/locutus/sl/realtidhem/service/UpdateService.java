package se.locutus.sl.realtidhem.service;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Timer;
import java.util.TimerTask;

import org.json.JSONException;
import org.json.JSONObject;

import se.locutus.sl.realtidhem.DeviationMessageFilter;
import se.locutus.sl.realtidhem.R;
import se.locutus.sl.realtidhem.SLLocationListener;
import se.locutus.sl.realtidhem.config.HomeWidgetConfiguration;
import se.locutus.sl.realtidhem.config.WidgetConfiguration;
import se.locutus.sl.realtidhem.util.BallGraphics;
import se.locutus.sl.realtidhem.util.ConnectionPolicy;
import se.locutus.sl.realtidhem.util.ContentExtractors;
import se.locutus.sl.realtidhem.util.ContentLoader;
import se.locutus.sl.realtidhem.widgetproviders.SLRealtidWidget;
import se.locutus.sl.realtidhem.widgetproviders.SLRealtidWidgetBall;
import se.locutus.sl.realtidhem.widgetproviders.SLRealtidWidgetHome;
import se.locutus.sl.realtidhem.widgetproviders.SLRealtidWidgetSmall;



import android.annotation.SuppressLint;
import android.app.PendingIntent;
import android.app.Service;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.PackageManager.NameNotFoundException;
import android.media.AudioManager;
import android.net.ConnectivityManager;
import android.net.Uri;
import android.os.IBinder;
import android.preference.PreferenceManager;
import android.speech.tts.TextToSpeech;
import android.util.Log;
import android.widget.RemoteViews;

public class UpdateService extends Service {
  public static final String URL = "http://anka.locutus.se/";
  public static final String LOGTAG = UpdateService.class.toString();
  public static final int STALE_TIMEOUT = 51000;
  public static final int STALE_SECONDS = 30000;

  public static final long UPDATE_TIMEOUT =28000;
  public static final int UPDATE_METHOD_AUTOMATIC = 0;
  public static final int UPDATE_METHOD_MANUAL = 1;

  public static final int ONCLICK_DELAY = 3000;

  public static final int STANDARD_REFRESH_DELAY = 35000;
  public static final int BACKGROUND_REFRESH_DELAY = 15000;
  public static final int WAKE_START_DELAY = 4500;
  public static final int STANDARD_START_DELAY = 1000;

  public static final int UPDATE_TRY_AGAIN = 14000;

  public static final int CLICK_DELAY = 1000;
  public static final int CONFIG_CHANGE_DELAY = 500;


  public static final int AUTOUPDATE_TIMEOUT = 5*60*1000;

  public static int API_VERSION;

  private static SLLocationListener locationL;
  public static String[] touchMsg; 

  private Timer updateTimer;
  private MyTask updateTask; 
  private String launcher;

  private String locale;
  private String openURL;

  private static UpdateServiceBroadcastReceiver receiver;
  private static HashSet<Integer> confirmedIDs = new HashSet<Integer>();
  private static boolean screenOn = true;

 // private boolean updateIsRunning = false;
  private boolean forceUpdate = false;

  private int scrollSpeed = 100;

  private boolean batteryOK = true;
  private boolean automaticUpdate = false;
  private boolean needsLocation = false;

  private int ballScale = 60;
  private int minDistance = 5000;
  private int lastOKScale = ballScale;
  private TextToSpeech ttsengine = null;
  private boolean ballAutoScale = true;

  private String idleTextMessage = null;
  private String usedURL;
  private boolean messageFromConfig = true;

  private boolean headSetMode = false;
  private boolean headSetConnected = false;
  private boolean isInBackgroundMode = false;
  private long lastTouched;

  private static UpdateService mInstance;
  private DeviationMessageFilter deviations;
  @SuppressLint("UseSparseArrays")
  private HashMap<Integer, WidgetConfiguration> widgetConfigurations = 
      new HashMap<Integer, WidgetConfiguration>();
  private AppWidgetManager appWidgetManager;

  @Override
  public void onCreate() {
    super.onCreate();

    BallGraphics.init();
    ConnectionPolicy.init(this);
    if (mInstance != null)
      Log.e(LOGTAG, "Service instance replaced!");

    mInstance = this;
    touchMsg = this.getResources().getStringArray(R.array.updateTryManual);
    usedURL = URL+"F?sid=";
    appWidgetManager =  AppWidgetManager.getInstance(this);

    Context context = this.getApplicationContext();
    unregisterReceiver(context);
    receiver = new UpdateServiceBroadcastReceiver(this);

    SharedPreferences settings = 
        PreferenceManager.getDefaultSharedPreferences(getBaseContext());

    idleTextMessage = settings.getString("msg", null);
    openURL = settings.getString("url", null);

    Locale locale;
    if (settings.contains("locale")) {
      this.locale = settings.getString("locale", "sv");
      locale = new Locale(this.locale);
      Locale.setDefault(locale);
      android.content.res.Configuration config = 
          new android.content.res.Configuration();
      config.locale = locale;
      getBaseContext().getResources().updateConfiguration(config,
            getBaseContext().getResources().getDisplayMetrics());
    } else {
      this.locale = "sv";
      locale = new Locale(this.locale);
    }

    if (!settings.contains("launcher")) {
      Log.w(LOGTAG, "Settings does not contain launcher package, using default");
    }
    this.launcher = settings.getString("launcher", "com.android.launcher");
    try {
      this.ballScale = Integer.parseInt(settings.getString("ballScale", "60"));
    } catch (Exception e) {
      SharedPreferences.Editor edit  = settings.edit();
      edit.remove("ballScale");
      edit.putString("ballScale",""+60);
      edit.commit();
    }
    this.ballAutoScale = settings.getBoolean("ballAutoScale", false);
    try {
      this.minDistance = 1000*(Integer.parseInt(settings.getString("minDistance", "5")));
    } catch (Exception e) {
      SharedPreferences.Editor edit  = settings.edit();
      edit.remove("minDistance");
      edit.putString("minDistance",""+5);
      edit.commit();
    }

    int method;
    try {
      method = Integer.parseInt(settings.getString("updateMethod","1"));
    }catch (Exception e) {
      method = settings.getInt("updateMethod",0);
      SharedPreferences.Editor edit  = settings.edit();
      edit.remove("updateMethod");
      edit.putString("updateMethod",""+method);
      edit.commit();
    }

    try {
      scrollSpeed = Integer.parseInt(settings.getString("scrollSpeed","100"));
    } catch (Exception e) {
      Log.w(LOGTAG, "Unable to parse property 'scrollSpeed' from settings");
    }

    automaticUpdate = (method == UPDATE_METHOD_AUTOMATIC);
    countWidgets(settings);
     
    deviations = new DeviationMessageFilter(this,settings);

    if( confirmedIDs.size() == 0) {
      Log.w(LOGTAG, "No confirmed ids, shutting down service");
       UpdateService.this.disableTimer();
       stopSelf();
      return;
    }

    PackageInfo pInfo = null;
    try {
      pInfo = getPackageManager().getPackageInfo(this.getPackageName(), 
                                                 PackageManager.GET_META_DATA);
    } catch (NameNotFoundException e) {  
      e.printStackTrace();
    }
    API_VERSION = pInfo.versionCode;

    if (this.headSetMode) {
      AudioManager am = (AudioManager)this.getSystemService(AUDIO_SERVICE);
      this.headSetConnected =
          ((am.getRouting(am.getMode()) & AudioManager.ROUTE_HEADSET) == 
              AudioManager.ROUTE_HEADSET);
      if (this.ttsengine == null) {
        ttsengine = new TextToSpeech(this, null);
      }
    }

    if (this.ttsengine != null) {
      if (this.ttsengine.isLanguageAvailable(locale) == TextToSpeech.LANG_NOT_SUPPORTED) {
        this.locale = "en";
        this.ttsengine.setLanguage(Locale.US);
      } else {
        this.ttsengine.setLanguage(locale);
      }
    }

    context.registerReceiver(receiver,
                             new IntentFilter(Intent.ACTION_CONFIGURATION_CHANGED));
    if (this.automaticUpdate) {
      context.registerReceiver(receiver,
          new IntentFilter(Intent.ACTION_BATTERY_LOW));
      context.registerReceiver(receiver,
          new IntentFilter(Intent.ACTION_BATTERY_OKAY));
      context.registerReceiver(receiver,
          new IntentFilter(ConnectivityManager.ACTION_BACKGROUND_DATA_SETTING_CHANGED));
    }
    if (this.headSetMode) {
      context.registerReceiver(receiver,
          new IntentFilter(Intent.ACTION_HEADSET_PLUG));
    }

    if (this.automaticUpdate || this.headSetMode) {
      context.registerReceiver(receiver,
          new IntentFilter(Intent.ACTION_SCREEN_ON));
      context.registerReceiver(receiver,
          new IntentFilter(Intent.ACTION_SCREEN_OFF));
    }

     initTimer(context);

    locationL = new SLLocationListener();
    if (needsLocation)
       locationL.start(this);

    for (WidgetConfiguration config : widgetConfigurations.values()) {
      config.getRemoteViews(true);
    }

     setOnpendingEvents( this);
  }

  public String getLocale() {
    return locale;
  }

  private boolean autoTimeOut(long time) {
    return (time-lastTouched) > AUTOUPDATE_TIMEOUT;
  }


  public static void setScreenOn(boolean screenOn) {
    UpdateService.screenOn = screenOn;
  }

  public boolean isBatteryOK() {
    return batteryOK;
  }

  public void setBatteryOK(boolean batteryOK) {
    this.batteryOK = batteryOK;
  }

  public void initTimer(Context context) {
    initTimer(context,  STANDARD_START_DELAY, STANDARD_REFRESH_DELAY);
  }

  public boolean isAutomatic() {
    return this.automaticUpdate;
  }

  public void headSetUpdate() {
    AppWidgetManager manager = AppWidgetManager.getInstance(this);
    for (WidgetConfiguration c : widgetConfigurations.values()) {
      if (c.headSetMode && c.runUpdate==0) {
        c.runUpdate = System.currentTimeMillis();
        c.touchCount = 1;
        ServiceThreads.UpdateThread u = new ServiceThreads.UpdateThread(c, manager, this);
        u.start();
      }
    }
  }

  public boolean headsetOn() {
    return this.headSetMode && this.headSetConnected;
  }

  public void initTimer(Context context, int startDelay, int triggerDelay) {
    if( updateTimer != null) {
      disableTimer();
    }
    updateTimer = new Timer();
    updateTask = new MyTask();
    updateTimer.scheduleAtFixedRate(updateTask, startDelay, triggerDelay);
    lastTouched = System.currentTimeMillis();
    stopAllThreads();
  }

  public void disableTimer() {
    if( updateTimer != null) {
      updateTimer.cancel();
      updateTimer.purge();
      updateTimer = null;
    }
    stopAllThreads();
  }

  public static int activeWidgets() {
    if( mInstance == null)
      return 0;

    return confirmedIDs.size();
  }

  public boolean isAtHomeScreen() {
    return ConnectionPolicy.isActive(this, launcher);
  }

  public int getScrollSpeed() {
    return scrollSpeed;
  }

  private void countWidgets(SharedPreferences settings) {
    AppWidgetManager manager = AppWidgetManager.getInstance(this);
    int[] nids = manager.getAppWidgetIds(new ComponentName(this, SLRealtidWidget.class));

    HashSet<Integer> smallIds = new HashSet<Integer>();
    HashSet<Integer> ballIds = new HashSet<Integer>();
    HashSet<Integer> homeIds = new HashSet<Integer>();

    confirmedIDs.clear();

    for( int i = 0; i<nids.length; i++)
      if(settings.getString("sid"+nids[i], "-1") != "-1") {
        if(!settings.getBoolean("configurationOK"+nids[i], false)) {
          WidgetConfiguration.deleteWidget(nids[i], this);
          disableWidget(nids[i],WidgetConfiguration.WIDGET_SIZE_NORMAL, "Uppgraderad, skapa om mig!");
        }
        else
          confirmedIDs.add(nids[i]);
      }

    int[] sids = manager.getAppWidgetIds(new ComponentName(this, SLRealtidWidgetSmall.class));

    for( int i = 0; i<sids.length; i++)
      if(settings.getString("sid"+sids[i], "-1") != "-1") {
        if(!settings.getBoolean("configurationOK"+sids[i], false)) {
          WidgetConfiguration.deleteWidget(sids[i], this);
          disableWidget(sids[i],WidgetConfiguration.WIDGET_SIZE_SMALL, "Skapa om mig!");
        } else {
          confirmedIDs.add(sids[i]);
          smallIds.add(sids[i]);
        }
      }


    int[] bids = manager.getAppWidgetIds(new ComponentName(this, SLRealtidWidgetBall.class));
    for( int i = 0; i<bids.length; i++)
      if(settings.getString("sid"+bids[i], "-1") != "-1") {
        if(!settings.getBoolean("configurationOK"+bids[i], false)) {
          WidgetConfiguration.deleteWidget(bids[i], this);
          disableWidget(bids[i],WidgetConfiguration.WIDGET_SIZE_BALL, "Ta bort");
        }else {
          confirmedIDs.add(bids[i]);
          ballIds.add(bids[i]);
        }
      }

    if( ballIds.size() > 0)
      BallGraphics.init();

    int[] homeids = manager.getAppWidgetIds(new ComponentName(this, SLRealtidWidgetHome.class));
    for( int i = 0; i<homeids.length; i++)
      if(settings.getString("sid"+homeids[i], "-1") != "-1") {
        if(!settings.getBoolean("configurationOK"+homeids[i], false)) {
          WidgetConfiguration.deleteWidget(homeids[i], this);
        }
        else
          confirmedIDs.add(homeids[i]);
          homeIds.add(homeids[i]);
      }

    for (Integer widgetId : confirmedIDs) {
      WidgetConfiguration config = null;
      if (homeIds.contains(widgetId)) {
        config = new HomeWidgetConfiguration(settings, widgetId, this, this);
      } else {
        config = new WidgetConfiguration(settings, widgetId, this);
      }

      if (settings.getBoolean("tts"+widgetId, false) && this.ttsengine == null) {
        ttsengine = new TextToSpeech(this, null);
      }

      needsLocation = config.isAutomatiSelection() || needsLocation;
      headSetMode = config.usesHeadSet() || headSetMode;

      if (smallIds.contains(widgetId)) {
        config.setWidgetSize(WidgetConfiguration.WIDGET_SIZE_SMALL, settings);
      } else if (ballIds.contains(widgetId)) {
        config.setWidgetSize(WidgetConfiguration.WIDGET_SIZE_BALL, settings);
        RemoteViews remoteViews = config.getRemoteViews(true);
        remoteViews.setImageViewBitmap(R.id.widgetmain, 
            BallGraphics.getStaleGraphics(null,  config.getLocationTextColor(0)));
        manager.updateAppWidget(widgetId, remoteViews);
      } else { 
       config.setWidgetSize(WidgetConfiguration.WIDGET_SIZE_NORMAL,settings);
      }
      widgetConfigurations.put(widgetId, config);
    }
    Log.i(LOGTAG,"Found "+confirmedIDs.size()+" active widgets");
  }

  private void handeOnStart(Intent intent, int startId ) {
    SharedPreferences settings = PreferenceManager.getDefaultSharedPreferences(getBaseContext()); 
    if (intent != null && intent.getExtras() != null && 
        intent.getExtras().getBoolean("updateLauncher")) {
      String launcher = 
          ConnectionPolicy.findLauncher(this, this.getClass().getPackage().getName());
      SharedPreferences.Editor edit = settings.edit();
      edit.putString("launcher", launcher);
      edit.commit();
      this.launcher = launcher;
      Log.i(LOGTAG, "Launcher set to"+launcher);
     } 
  }

  @Override
  public void onStart(Intent intent, int startId) {
    handeOnStart(intent, startId );
  }

  public static final int START_STICKY =  0x00000001;
  public int onStartCommand(Intent intent, int flags, int startId) {
      handeOnStart(intent, startId );
    return START_STICKY;
  }


  public static void unregisterReceiver(Context context) {
     if(receiver != null) {
       try{
         context.unregisterReceiver( receiver);
       } catch (Exception e) {
         Log.w(LOGTAG,"receiver not registered exception");
       }
       receiver = null;
     }
     if(UpdateService.locationL != null) {
       try{
         locationL.stop();
       } catch (Exception e) {
         Log.w(LOGTAG,"Location unregister exception");
       }
       locationL = null;
     }
  }

   @Override
  public void onDestroy() {
    Context context = this.getApplicationContext();
    unregisterReceiver(context);
    disableTimer();
    if (ttsengine != null) {
      ttsengine.stop();
      ttsengine.shutdown();
      ttsengine = null;
    }
    mInstance = null;
  }



  public boolean isStale() {
    long time = System.currentTimeMillis();
    for (WidgetConfiguration c : widgetConfigurations.values()) {
      if (!c.isStale(time))
        return false;
    }
    return true;
  }


  public boolean needsUpdate() {
    long time = System.currentTimeMillis();
     for (WidgetConfiguration c : widgetConfigurations.values()) {
       if (c.needUpdate(time))
         return true;
     }
     return false;
  }

  public void setLine(int id,RemoteViews v, WidgetConfiguration config, CharSequence s) {
    if( config.getWidgetSize() == WidgetConfiguration.WIDGET_SIZE_BALL ){
      if(id == R.id.widgetline1) {
        v.setImageViewBitmap(R.id.widgetmain, 
            BallGraphics.getStaleGraphics( (String)s, 
            config.getActiveLocationTextColor() ));
      }
    }
    else
      v.setTextViewText(id, s);
  }

  public void setLine(int id, WidgetConfiguration config, CharSequence s) {
    if( config.getWidgetSize() == WidgetConfiguration.WIDGET_SIZE_BALL ){
      if(id == R.id.widgetline1) {
        config.views.setImageViewBitmap(R.id.widgetmain, BallGraphics.getStaleGraphics( (String)s, config.getActiveLocationTextColor()));
      }
    }
    else
      config.views.setTextViewText(id, s);
  }

  public void setStaleMessages(String line1, String text, boolean isFinal) {
    for (WidgetConfiguration config : widgetConfigurations.values())
      setStaleMessages(config, line1, text, isFinal);
  }

  public void setStaleMessages(WidgetConfiguration config,String line1, String text, boolean isFinal) {
    if (config.errorMessageSet) return;
    if (config.views == null) refreshViews(config.id);

    AppWidgetManager manager = AppWidgetManager.getInstance(this);
    if (config.getWidgetSize() != WidgetConfiguration.WIDGET_SIZE_BALL) {
      setLine(R.id.widgetline1, config, line1);
      if (idleTextMessage != null) {
        text = idleTextMessage;
      }
      setLine(R.id.widgettext, config, text);
      setLine(R.id.widgetmin, config, "");
    } else {
      config.views.setImageViewBitmap(R.id.widgetmain, BallGraphics.getStaleGraphics(config.getName(), config.getActiveLocationTextColor()));
    }

    manager.updateAppWidget(config.getID(), config.views);
    config.staleMessageSet = isFinal;
    config.line2=text;
  }

   public void disableWidget(int id,int type,String msg) {
     RemoteViews remoteViews;
     if( type == WidgetConfiguration.WIDGET_SIZE_BALL) {
       remoteViews =new RemoteViews(getPackageName(), R.layout.ball_layout);
       remoteViews.setImageViewBitmap(R.id.widgetmain, BallGraphics.getErrorGraphics(msg));
     } else {
       remoteViews =new RemoteViews(getPackageName(), R.layout.widgetlayout_t1);
       remoteViews.setTextViewText(R.id.widgettag, msg);
       remoteViews.setTextViewText(R.id.widgettext, msg);
       remoteViews.setTextViewText(R.id.widgetline1, msg);
     }
     AppWidgetManager manager = AppWidgetManager.getInstance(this);
     manager.updateAppWidget(id, remoteViews);
   }
  
   public void setErrorMessages( WidgetConfiguration config,String line1, String text) {
     RemoteViews remoteViews = config.getRemoteViews(true);
     AppWidgetManager manager = AppWidgetManager.getInstance(this);
     if( config.getWidgetSize() != WidgetConfiguration.WIDGET_SIZE_BALL) {
       setLine(R.id.widgetline1, config, line1);
       setLine(R.id.widgettext, config, text);
       setLine(R.id.widgetmin, config, "");
     } else {
       remoteViews.setImageViewBitmap(R.id.widgetmain, BallGraphics.getErrorGraphics(line1));
     }
     try {       
       manager.updateAppWidget(config.getID(), remoteViews);
     } catch(RuntimeException e) {
       String msg = e.getMessage();
       if( msg.equals("system server dead?"))
         Log.e("sl","System server dead received");
       }
       config.errorMessageSet = true;
       config.line2 = text;
     }
   

   
   
  public static void sendDebugTrace(StackTraceElement[] e,String additional) {
    ContentLoader c = new ContentLoader(false);
    StringBuilder s = new StringBuilder(additional);
    s.append("\n\n");
    for( StackTraceElement g : e) {
      s.append(g.toString());
      s.append("\n");
    }
    try { 
      c.loadUrl(
          "http://slrealtime.appspot.com/?debug=true&content="+android.net.Uri.encode(s.toString())); 
    } catch (Exception ep) {
      Log.e(LOGTAG, "ERROR SENDING STACKTRACE");
    }
    c.shutdown();
  }

  private class MyTask extends TimerTask {
    @Override
    public void run() {
      try {
        UpdateService.this.runUpdate();
      } catch (Exception e) {
        sendDebugTrace(e.getStackTrace(),"Timer:"+e.toString()+e.getMessage()+" version:"+API_VERSION);
        e.printStackTrace();
      }
    }
  }


 /*  private int indexFromId(int id) {
    for( int i = 0; i<widgetConfigurations.length; i++)
      if( widgetConfigurations[i].getID()==id)
        return i;
      return -1;
  }*/

  private Thread autoUpdateThread;
  public void runUpdate() {
    final long time = System.currentTimeMillis();

    if (!this.automaticUpdate) {
      if (UpdateService.this.isInBackgroundMode  && 
          !ConnectionPolicy.isActive(UpdateService.this, launcher)) {
        return;
      } else if(UpdateService.this.isInBackgroundMode  && 
                ConnectionPolicy.isActive(UpdateService.this, launcher)){ /*return to normal mode*/
        disableTimer();
        initTimer(UpdateService.this, UpdateService.STANDARD_REFRESH_DELAY , UpdateService.STANDARD_REFRESH_DELAY);
      }
    }

    isInBackgroundMode = false;
    int testResult = ConnectionPolicy.shouldConnectNow(getApplicationContext(),launcher);
    boolean noBackgroundData =  testResult == ConnectionPolicy.NO_BACKGROUND_DATA;
    boolean noNetwork = testResult == ConnectionPolicy.NO_NETWORK_INFO;
    boolean wrongActiviy = testResult == ConnectionPolicy.ACTIVIY_ERROR;

    boolean autoUpdateTimeout = this.autoTimeOut(time);

    ContentLoader c = new ContentLoader(false);
    final ContentLoader c2 = new ContentLoader(false);

      /* per widget loop starts here */
      for (Integer id : this.widgetConfigurations.keySet()) {
        if (!screenOn) break;

        WidgetConfiguration config = widgetConfigurations.get(id);
        boolean isStale = config.isStale(time);
        boolean needsUpdate = config.needUpdate(time);

        if( !UpdateService.this.automaticUpdate || autoUpdateTimeout ) {
          if( isStale ) {
            setStaleMessages(config,(String)getBaseContext().getResources().getText(R.string.manually), (String)getBaseContext().getResources().getText(R.string.clickToUpdate),true);
          }
          continue;
        }

        if(!needsUpdate) {
          continue;
        }

        if(!config.staleMessageSet && !config.errorMessageSet ) {
          if( !batteryOK && isStale  ) {
            setStaleMessages(config,(String)getBaseContext().getResources().getText(R.string.batteryLow), (String)getBaseContext().getResources().getText(R.string.clickToUpdate),true);
          } else if( isStale ) {
            setStaleMessages(config,(String)getBaseContext().getResources().getText(R.string.updateSoon), (String)getBaseContext().getResources().getText(R.string.clickToUpdateDirty),true);
          }
        }

        if( !batteryOK  || wrongActiviy)
          continue;

        if( isStale ) {
          if(noBackgroundData) 
            setErrorMessages(config,(String)getBaseContext().getResources().getText(R.string.backgroundDataError), (String)getBaseContext().getResources().getText(R.string.backgroundDataErrorHelper));
          else if(noNetwork)
            setErrorMessages(config,(String)getBaseContext().getResources().getText(R.string.netError), (String)getBaseContext().getResources().getText(R.string.netErrorHelper));
        }

        //Log.w(LOGTAG, "Settings: data:"+noBackgroundData+" net:"+noNetwork);
        if(!noBackgroundData && !noNetwork) {
          //Log.w(LOGTAG, "Running update");
          if(isStale) {
            setLine(R.id.widgetline1, config, touchMsg[0]);
            if( this.idleTextMessage != null)
              setLine(R.id.widgettext, config,  idleTextMessage);
            appWidgetManager.updateAppWidget(id, config.views);
          }

  

          /* I heard you like threads! */
          if (autoUpdateThread == null) {
            final WidgetConfiguration config2 = widgetConfigurations.get(id);
            final int widgetIdForThread2 = id;
            autoUpdateThread =new Thread() { public void run() {
              config2.runUpdate = time;
              if( confirmedIDs.contains(widgetIdForThread2) &&  performJSONUpdate(c2,config2, appWidgetManager, true, time)) {
                config2.errorMessageSet = false;
                config2.staleMessageSet = false;
              }
              autoUpdateThread = null;
            } };
            autoUpdateThread.start();
          } else {
            config.runUpdate = time;
            if( confirmedIDs.contains(id) &&  performJSONUpdate(c,config, appWidgetManager,true,time)) {
              config.staleMessageSet = false;
              config.errorMessageSet = false;
            }
          }
        }
      }
      /* per widget loop stops here */

      boolean isGlobalStale = isStale();
         
      if( testResult == ConnectionPolicy.ACTIVIY_ERROR &&  isGlobalStale) { //every widget has gone stale!
            isInBackgroundMode = true;
          disableTimer();
          if( !automaticUpdate) {
            setStaleMessages((String)getBaseContext().getResources().getText(R.string.manually), (String)getBaseContext().getResources().getText(R.string.clickToUpdate),true);
          }  else {
            initTimer(UpdateService.this, UpdateService.BACKGROUND_REFRESH_DELAY ,UpdateService.BACKGROUND_REFRESH_DELAY);
          }
      }

      /* battery bad, don't run this crap! */
      if(!batteryOK && isGlobalStale) {
        Log.w(LOGTAG, "Low battery, shutting down timer");
        disableTimer();
      }

      /* battery bad, don't run this crap! */
      if(!this.automaticUpdate && isGlobalStale) {
        Log.w(LOGTAG, "Manual update, disabling timer");
        disableTimer();
      }


      if( autoUpdateThread != null) {
        try { autoUpdateThread.join(); } catch (Exception e) {};
      }
      c.shutdown();
      c2.shutdown();
    }

  public static PendingIntent createPendingIntentAction(Context c, String action, int widgetId) {
    Intent active = new Intent(c, SLRealtidWidget.class);
    active.setAction(action);
    active.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId);
    return PendingIntent.getBroadcast(c, widgetId, active, PendingIntent.FLAG_UPDATE_CURRENT);
  }

  public void setOnpendingEvents( final Context context) {
    AppWidgetManager manager = AppWidgetManager.getInstance(context); 
    if (UpdateService.this.widgetConfigurations != null) {
      for (int widgetId : widgetConfigurations.keySet()) {
        setOnPendingEvent(widgetId, manager, null, null);
      }
    }
  }

  private void setOnPendingEvent(int widgetId, AppWidgetManager manager,
      RemoteViews remoteViews, String info) {
    WidgetConfiguration config = widgetConfigurations.get(widgetId);
    if (manager == null) {
      manager = appWidgetManager; 
    }
    if (remoteViews == null) {
      remoteViews = config.views;
    }
    if (info == null) {
      info = config.getName();
    }

    UpdateService.this.setLine(R.id.widgettag, config, info);

    PendingIntent actionPendingIntent = 
        createPendingIntentAction(this,UpdateServiceBroadcastReceiver.ACTION_WIDGET_TOUCH, widgetId);
    remoteViews.setOnClickPendingIntent(R.id.widgetmain, actionPendingIntent);

    if (!config.isBall()) {
      actionPendingIntent = createPendingIntentAction(this,UpdateServiceBroadcastReceiver.ACTION_WIDGET_TOUCH_LEFT, widgetId);
      remoteViews.setOnClickPendingIntent(R.id.larrow, actionPendingIntent);

      actionPendingIntent = createPendingIntentAction(this,UpdateServiceBroadcastReceiver.ACTION_WIDGET_TOUCH_RIGHT, widgetId);
      remoteViews.setOnClickPendingIntent(R.id.rarrow, actionPendingIntent);

      if (!config.isRightSelect())
        remoteViews.setImageViewResource(R.id.rarrow, R.drawable.adummy);
      else
        remoteViews.setImageViewResource(R.id.rarrow, R.drawable.rarrow);


      if( !config.isLeftSelect())
        remoteViews.setImageViewResource(R.id.larrow, R.drawable.adummy);
      else
        remoteViews.setImageViewResource(R.id.larrow, R.drawable.larrow);

      actionPendingIntent = createPendingIntentAction(this,UpdateServiceBroadcastReceiver.ACTION_WIDGET_TOUCH_MIDDLE, widgetId);
      remoteViews.setOnClickPendingIntent(R.id.widgettext, actionPendingIntent);
    }
    manager.updateAppWidget(config.getID(), remoteViews);
  }

  public void setOnPendingEvent(int widgetId, RemoteViews remoteViews, String info) {
    setOnPendingEvent(widgetId, null, remoteViews, info);
  }

  public void setHeadSetStatus(boolean status) {
    headSetConnected = status;
  }

  public void refreshViews(int widgetId) {
    widgetConfigurations.get(widgetId).getRemoteViews(true);
  }

  public void saveMessageToConfig(String msg, String url) {
    SharedPreferences settings = PreferenceManager.getDefaultSharedPreferences(getBaseContext());   
    SharedPreferences.Editor edit = settings.edit();

    if( msg != null)
      edit.putString("msg", msg);
    if( url != null)
      edit.putString("url", url);
    edit.commit();
  }

    public boolean performJSONUpdate(ContentLoader c,WidgetConfiguration config, AppWidgetManager appWidgetManager, boolean automatic, long start ) {

      int widgetId = config.getID(); 
      boolean isStale = config.isStale(System.currentTimeMillis()); 
      boolean update = true;
      boolean setAnyWay = false;
      boolean success = false;
        int scale = this.ballScale;
      String line1 ="";
      String line2 ="";
      String min ="";
      String infoText = null;


      if( config.hasMultipleLocations() ) {
        if( config.isPositionError()) {
          update = false;
          setAnyWay = true;
            line1 = (String)UpdateService.this.getApplicationContext().getResources().getText(R.string.locationNotFound);
          min = "";        
          line2 = (String)UpdateService.this.getApplicationContext().getResources().getText(R.string.locationNotFoundHelper);
          config.errorMessageSet = true;
          config.updated();
        } else {

        if( locationL.isLocationEnabled() ){
          ///Log.w(LOGTAG, "Multiple locations detected");
          if( locationL.isStale() ) {
            locationL.manualRefresh();
          //  Log.w(LOGTAG,"Location manually refreshed");
            } 
          if( locationL.newLocationAvailable(config.lastLocationUpdate())){
            config.feedPostion(locationL.getLat(), locationL.getLng(),locationL.getAccuracy() ,locationL.getLastLocationUpdate());
            //Log.w(LOGTAG, "Rerefreshing location and remoteviews");
            config.getRemoteViews(true);
            setLine(R.id.widgettag, config, config.getName());
          }

          if( config.isFurtherThan(minDistance) && automatic) {
            update = false;
            if( isStale ) {
              setAnyWay = true;
                line1 = (String)UpdateService.this.getApplicationContext().getResources().getText(R.string.tooFar1);
              min = "";
              line2 = this.idleTextMessage != null ? this.idleTextMessage : (String)UpdateService.this.getApplicationContext().getResources().getText(R.string.tooFar2);
              config.setDataAge(UpdateService.STALE_TIMEOUT);
              config.updated();
              config.errorMessageSet = true;
            }
          }

        } else if(config.locationIsStale() && this.needsLocation) {
          update = false;
          setAnyWay = true;
            line1 = (String)UpdateService.this.getApplicationContext().getResources().getText(R.string.locationError);
          min = "";        
          line2 = (String)UpdateService.this.getApplicationContext().getResources().getText(R.string.locationErrorHelper);
          config.setDataAge(UpdateService.STALE_TIMEOUT-10000);
          config.errorMessageSet = true;
          config.updated();
        }
        }
      } else if( automatic ) {
        if( locationL.isStale() ) {
          locationL.manualRefresh();
        }
        if( locationL.newLocationAvailable(config.lastLocationUpdate())){
          config.feedPostion(locationL.getLat(), locationL.getLng(),locationL.getAccuracy(),locationL.getLastLocationUpdate());
          setLine(R.id.widgettag, config, config.getName());
        }

        if( !config.isPositionError() &&  !locationL.isStale() && config.isFurtherThan(minDistance)  ) {
          update = false;


          if( isStale ) {
            setAnyWay = true;
              line1 = (String)UpdateService.this.getApplicationContext().getResources().getText(R.string.tooFar1);
            min = "";        
            line2 = (String)UpdateService.this.getApplicationContext().getResources().getText(R.string.tooFar2);
            config.setDataAge(UpdateService.STALE_TIMEOUT);
            config.updated();
            config.errorMessageSet = true;
          }
        }
      }


      if( update ) {
        HashMap<String,String> params = new HashMap<String,String>();
        config.sendMessage(params, config.getID(), config.getLocationIndex());
        deviations.sendMessage(params, config.getID(), config.getLocationIndex());
        String url;

        if(config instanceof HomeWidgetConfiguration) {
          url = ContentExtractors.buildURL(params, UpdateService.getTripURL()); 
        } else {
          url = ContentExtractors.buildURL(params, UpdateService.getRealtimeURL());
        }

        Log.w(LOGTAG,"Loading from url"+url);
        int index = config.getLocationIndex();
        String data = c.loadUrl(url);
        if( start < config.runUpdate) return false; 

        if( index == config.getLocationIndex() && data != null && data.length() > 0 ) {
          try {
            JSONObject j = new JSONObject(data);

            line1 = j.getString("line1");
            line2 = j.getString("line2");
            if( j.has("secs") && config.useSeconds() ) {
              min = j.getString("secs");
              int secs = ContentExtractors.toSeconds(min);
              if( config.counter!= null)
                config.counter.setRunning(false);

              config.counter = new ServiceThreads.SecThread(appWidgetManager,config,config.isSmallFormat(), secs, this );
            }
            else
              min = j.getString("min");

            if( j.has("forceUpdate") ){
              forceUpdate = true;
            }

            if(this.ballAutoScale &&  j.has("scale")) {
              this.lastOKScale =  j.getInt("scale");
            }

            if( j.has("url") ) {
              this.openURL = j.getString("url");
            } else {
              this.openURL = null;
            }

            if( j.has("msg") ) {
              this.idleTextMessage = j.getString("msg");
              if( messageFromConfig) {
                saveMessageToConfig(this.idleTextMessage, this.openURL);
                messageFromConfig = false;
              }
            } else {
              this.idleTextMessage = null;
            }

            if(j.has("infoText")){
              infoText = j.getString("infoText");
            }

            deviations.parseMessage(j,config.getID(),config.getLocationIndex(), this);
            config.parseMessage(j, config.getID(),config.getLocationIndex(), this);
            config.updated();
            success = true;

          } catch (JSONException e) {
            e.printStackTrace();
            sendDebugTrace(e.getStackTrace(),"version:"+API_VERSION+"\n "+e.toString()+"\n"+data+data.length()+"\n URL:"+url);
          }
        }
      }

      if(!success && isStale && !config.errorMessageSet) {
          line1 = (String)UpdateService.this.getApplicationContext().getResources().getText(R.string.offline);
        min = "";
        line2 = (String)UpdateService.this.getApplicationContext().getResources().getText(R.string.offlineMsg);
        config.errorMessageSet = true;
        config.setDataAge(STALE_TIMEOUT-5000);
        setAnyWay = true;
      }

      if( config.runUpdate > start) {
        success = false;
        setAnyWay = false;
      }


      if( config.getWidgetSize() != WidgetConfiguration.WIDGET_SIZE_BALL) {

        if( forceUpdate ) {
          config.views.setTextViewText(R.id.widgetmin, "");                  
          config.views.setTextViewText(R.id.widgettext,getApplicationContext().getResources().getText(R.string.oldVersionHelper));
          config.views.setTextViewText(R.id.widgetline1, getApplicationContext().getResources().getText(R.string.oldVersion));
        } else if( success  || setAnyWay) {
          config.views.setTextViewText(R.id.widgetmin, min);                  
          config.views.setTextViewText(R.id.widgettext,line2);
          config.views.setTextViewText(R.id.widgetline1, line1);
            config.line2 = line2;
            config.line1 = line1;
            config.minLine = min; 
            if( infoText != null)
              config.views.setTextViewText(R.id.widgettag, infoText);
            else
              config.views.setTextViewText(R.id.widgettag, config.getName());
        }
        if( success ) {
          config.touchCount=0;;
          if(t != null)  
            t.setRunning(false);
        }
      } else {
        if( setAnyWay )
          config.views.setImageViewBitmap(R.id.widgetmain, BallGraphics.getErrorGraphics(line1));
        else {
          if(this.ballAutoScale) scale = this.lastOKScale;
          config.views.setImageViewBitmap(R.id.widgetmain, BallGraphics.drawGraphics(min,line1,scale,config.getActiveLocationTextColor()));
        }
      }

      try{
      if( config.counter!= null) config.counter.start();
      } catch(Exception e){

      }

      appWidgetManager.updateAppWidget(widgetId, config.views);
      return success;
    }

  public TextToSpeech getTtsengine() {
    return ttsengine;
  }

  /*public void resetText(AppWidgetManager manager) {
    if (updateIsRunning) {
      resetAfterUpdate = true;
      return;
    }

    stopAllThreads();

    for (int widgetId : widgetConfigurations.keySet()) {
      WidgetConfiguration config = widgetConfigurations.get(widgetId); 
      setLine(R.id.widgettext,config, config.line2);
      if (config.line1 != null)
        setLine(R.id.widgetline1, config, config.line1);

      setLine(R.id.widgetmin, config, config.minLine);
      setLine(R.id.widgettag, config, config.getName());
      PendingIntent actionPendingIntent = 
          createPendingIntentAction(UpdateService.this, 
              UpdateServiceBroadcastReceiver.ACTION_WIDGET_TOUCH, widgetId);
      config.views.setOnClickPendingIntent(R.id.widgetmain, actionPendingIntent);
      manager.updateAppWidget(widgetId, config.views);
    }
  }*/

  private ServiceThreads.ScrollThread t;

  public void stopAllThreads() {
    if (t != null)
      t.setRunning(false);

    for (WidgetConfiguration c : this.widgetConfigurations.values()) {
      if (c.counter != null)
        c.counter.setRunning(false);
    }
  }


  public void changeStopIndex(int widgetId, int translate) {
    WidgetConfiguration config = widgetConfigurations.get(widgetId);
    if (config.hasMultipleLocations()) {
      if ((config.isLeftSelect() && translate==-1) || (config.isRightSelect() && translate==1) ) {
        if (locationL!= null) 
          config.translateLocationIndexByOffset(translate, locationL.getLat(), locationL.getLng());
        else
          config.translateLocationIndexByOffset(translate, 0.0, 0.0);

        refreshViews(widgetId);
        disableTimer();
        initTimer(this);
      }
    }
    widgetTouchedEvent(widgetId);
  }


  public static void touchWidget(int id,Context context){
    if (UpdateService.mInstance == null) {
      Intent i = new Intent(context, UpdateService.class);
      context.stopService(i);
      Intent is = new Intent(context, UpdateService.class);
      context.startService(is);
    } else {
      if( mInstance.forceUpdate ) {
        String pname = mInstance.getClass().getPackage().getName();
        Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse("market://search?q=pname:"+pname));
        i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        mInstance.forceUpdate = false;
        mInstance.startActivity(i);
        return;
      } else {
        mInstance.widgetTouchedEvent(id);
      }
    }
  }

  //testing only.
  public static void setInstance(UpdateService service) {
    mInstance = service;
  }

  public static UpdateService getInstance() {
    return mInstance;
  }

  public void widgetTouchedEvent(final int widgetId) {
    if (widgetConfigurations.get(widgetId) == null) {
      stopSelf();
      Intent is = new Intent(this, UpdateService.class);
      startService(is);
      return;
    }

    final AppWidgetManager manager = AppWidgetManager.getInstance(this);

    lastTouched = System.currentTimeMillis();
    if (!automaticUpdate && this.updateTimer == null)
      initTimer(this, STANDARD_REFRESH_DELAY, STANDARD_REFRESH_DELAY);

    boolean startConfigure = false;

    WidgetConfiguration config = widgetConfigurations.get(widgetId);
    final int id = config.getID();

    if (t != null)
      t.setRunning(false);

    boolean isStale = config.isStale(lastTouched);
    RemoteViews remoteViews = config.getRemoteViews(true);

    Log.i(LOGTAG,"Touch widget "+id+" stale:"+isStale);

    if (isStale) {
      if (config.clicked(lastTouched) && config.runUpdate == 0 || (lastTouched-config.runUpdate) > UpdateService.UPDATE_TRY_AGAIN) {
        config.runUpdate = lastTouched;
        config.touchCount = 1;
        ServiceThreads.UpdateThread u = new ServiceThreads.UpdateThread(config,manager,this);
        u.start();
      } else {
        config.touchCount++;
        String msg =touchMsg[config.touchCount % touchMsg.length];

        if( config.touchCount > 18 && this.ttsengine != null) {
          ttsengine.speak(msg, TextToSpeech.QUEUE_FLUSH, null);
        }

        config.line1 = msg;
        setLine(R.id.widgetline1, config, msg);
        manager.updateAppWidget(id, remoteViews);
      }
    } else { /*Widget is not stale!*/
      if( config.isFastClick(lastTouched) ) {
        config.touchCount++;
        if (config.touchCount >= 2) {
          this.stopAllThreads();
          startConfigure = true;
          config.touchCount =0;
          Intent configIntent = config.getConfigurationIntent(this);
          configIntent.putExtra("title", idleTextMessage);
          configIntent.putExtra("url", openURL);
          startActivity(configIntent);
        }
      } else {
        config.touchCount =0;
      }
      config.clicked(lastTouched);
    }


    if( !startConfigure && config.getWidgetSize() != WidgetConfiguration.WIDGET_SIZE_BALL) {
      t = new ServiceThreads.ScrollThread(manager, config, UpdateService.this);
      t.start();
    } 
  }

  @Override
  public IBinder onBind(Intent intent) {
    return null;
  }

  public static void widgetDeleted( int id ) {
    if( mInstance != null) {
      confirmedIDs.remove(id);
      if (confirmedIDs.size() == 0) {
        mInstance.stopSelf();
      }
    }
  }

  public boolean hasLocation() {
    return locationL != null && locationL.getLat() != 0.0;
  }

  public SLLocationListener getLocationListener() {
    return locationL;
  }

  public String getUsedURL(){
    return mInstance.usedURL;
  }
  public static String getRealtimeURL(){
    return URL+"F";
  }
  public static String getTripURL() {
    return URL+"T";
  }

  public static boolean hasInstance() {
    return mInstance != null;
  }


  public void linkTouch(int widgetId) {
    WidgetConfiguration config = widgetConfigurations.get(widgetId);
    if (config.isStale(System.currentTimeMillis()) && this.idleTextMessage != null && this.idleTextMessage.equals( config.line2) && this.openURL != null  && openURL.startsWith("http://anka.locutus.se/")) {
      Intent browserIntent = new Intent("android.intent.action.VIEW", Uri.parse(openURL));
      browserIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
      startActivity(browserIntent);
    } else {
      widgetTouchedEvent(widgetId);
    }
  }

  //public static void update(AppWidgetManager appWidgetManager) {
    //if( mInstance != null) 
    //  mInstance.resetText(appWidgetManager);
 // }

  public static int getAPIVersion(){
    return API_VERSION;
  }  

  public String getIdleTextMessage() {
    return idleTextMessage;
  }

  public WidgetConfiguration getWidgetConfiguration(int id) {
    return widgetConfigurations.get(id);
  }

}
