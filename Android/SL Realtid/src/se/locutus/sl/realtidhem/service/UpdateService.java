package se.locutus.sl.realtidhem.service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.Timer;
import java.util.TimerTask;

import org.json.JSONException;
import org.json.JSONObject;

import se.locutus.sl.realtidhem.DeviationMessageFilter;
import se.locutus.sl.realtidhem.R;
import se.locutus.sl.realtidhem.SLLocationListener;
import se.locutus.sl.realtidhem.config.ConfigurationManager;
import se.locutus.sl.realtidhem.config.HomeWidgetConfiguration;
import se.locutus.sl.realtidhem.config.WidgetConfiguration;
import se.locutus.sl.realtidhem.util.BallGraphics;
import se.locutus.sl.realtidhem.util.ConnectionPolicy;
import se.locutus.sl.realtidhem.util.ContentExtractors;
import se.locutus.sl.realtidhem.util.ContentLoader;
import se.locutus.sl.realtidhem.widgetproviders.RealtimeWidgetGenericProvider;
import se.locutus.sl.realtidhem.widgetproviders.SLRealtidWidget;
import se.locutus.sl.realtidhem.widgetproviders.SLRealtidWidgetBall;
import se.locutus.sl.realtidhem.widgetproviders.SLRealtidWidgetHome;
import se.locutus.sl.realtidhem.widgetproviders.SLRealtidWidgetSmall;

import android.annotation.SuppressLint;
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
import android.net.Uri;
import android.os.IBinder;
import android.preference.PreferenceManager;
import android.speech.tts.TextToSpeech;
import android.util.Log;
import android.widget.RemoteViews;

public class UpdateService extends Service {
  public static final String URL = "http://anka.locutus.se/";
  private static final String LOGTAG = UpdateService.class.getSimpleName();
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

  private static SLLocationListener locationListener;
  public static String[] touchMsg; 

  private Timer updateTimer;
  private MyTask updateTask; 
  private String launcher;

  private String locale;
  private String openURL;

  private UpdateServiceBroadcastReceiver receiver;
  private boolean screenOn = true;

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

  private boolean isInBackgroundMode = false;
  private long lastTouched;

  private static UpdateService mInstance;
  private DeviationMessageFilter deviations;
  @SuppressLint("UseSparseArrays")
  private HashMap<Integer, WidgetConfiguration> widgetConfigurations = 
      new HashMap<Integer, WidgetConfiguration>();
  private AppWidgetManager appWidgetManager;
  private Thread autoUpdateThread;
  private ServiceThreads.ScrollThread scrollThread;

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

    if (widgetConfigurations.size() == 0) {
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

    if (this.ttsengine != null) {
      if (this.ttsengine.isLanguageAvailable(locale) == TextToSpeech.LANG_NOT_SUPPORTED) {
        this.locale = "en";
        this.ttsengine.setLanguage(Locale.US);
      } else {
        this.ttsengine.setLanguage(locale);
      }
    }
    if (this.automaticUpdate) {
      context.registerReceiver(receiver,
          new IntentFilter(Intent.ACTION_BATTERY_LOW));
      context.registerReceiver(receiver,
          new IntentFilter(Intent.ACTION_BATTERY_OKAY));
      context.registerReceiver(receiver,
          new IntentFilter(Intent.ACTION_SCREEN_ON));
      context.registerReceiver(receiver,
          new IntentFilter(Intent.ACTION_SCREEN_OFF));
    }
    initTimer(context);

    locationListener = new SLLocationListener();
    if (needsLocation)
       locationListener.start(this);
  }

 /* public void linkTouch(int widgetId) {
    WidgetConfiguration config = widgetConfigurations.get(widgetId);
    if (config.isStale(System.currentTimeMillis()) && idleTextMessage != null &&
        idleTextMessage.equals(config.line2) && openURL != null  
        && openURL.startsWith("http://anka.locutus.se/")) {
      Intent browserIntent = new Intent("android.intent.action.VIEW", Uri.parse(openURL));
      browserIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
      startActivity(browserIntent);
    } else {
      widgetTouchedEvent(widgetId);
    }
  }*/

  public void initTimer(Context context) {
    initTimer(context,  STANDARD_START_DELAY, STANDARD_REFRESH_DELAY);
  }

  public void initTimer(Context context, int startDelay, int triggerDelay) {
    if (updateTimer != null) {
      disableTimer();
    }
    updateTimer = new Timer();
    updateTask = new MyTask();
    updateTimer.scheduleAtFixedRate(updateTask, startDelay, triggerDelay);
    lastTouched = System.currentTimeMillis();
    stopAllThreads();
    Log("Timer started");
  }

  public void disableTimer() {
    if (updateTimer != null) {
      updateTimer.cancel();
      updateTimer.purge();
      updateTimer = null;
    }
    stopAllThreads();
    Log("Timer disabled");
  }

  public static int activeWidgets() {
    if (mInstance == null)
      return 0;

    return mInstance.widgetConfigurations.size();
  }

  private void verifyWidgetIds(SharedPreferences settings, int[] ids, Set<Integer> verifiedSet) {
    for (int i = 0; i<ids.length; i++) {
      if (settings.getString("sid"+ids[i], "-1") == "-1" ||
          !settings.getBoolean("configurationOK"+ids[i], false)) {
        ConfigurationManager.deleteWidget(ids[i], this);
        disableWidget(ids[i],WidgetConfiguration.WIDGET_SIZE_NORMAL, 
            "Uppgraderad, skapa om mig!");
      } else {
        verifiedSet.add(ids[i]);
      }
    }
  }

  private void countWidgets(SharedPreferences settings) {
    AppWidgetManager manager = AppWidgetManager.getInstance(this);

    HashSet<Integer> smallIds = new HashSet<Integer>();
    HashSet<Integer> ballIds = new HashSet<Integer>();
    HashSet<Integer> homeIds = new HashSet<Integer>();
    HashSet<Integer> allIds = new HashSet<Integer>();

    verifyWidgetIds(settings,
        manager.getAppWidgetIds(new ComponentName(this, SLRealtidWidget.class)), allIds);

    verifyWidgetIds(settings,
        manager.getAppWidgetIds(new ComponentName(this, SLRealtidWidgetSmall.class)), smallIds);

    verifyWidgetIds(settings,
        manager.getAppWidgetIds(new ComponentName(this, SLRealtidWidgetBall.class)), ballIds);

    if (ballIds.size() > 0)
      BallGraphics.init();

    verifyWidgetIds(settings,
        manager.getAppWidgetIds(new ComponentName(this, SLRealtidWidgetHome.class)), homeIds);

    allIds.addAll(smallIds);
    allIds.addAll(homeIds);
    allIds.addAll(ballIds);

    for (Integer widgetId : allIds) {
      WidgetConfiguration config = null;
      if (homeIds.contains(widgetId)) {
        config = new HomeWidgetConfiguration(settings, widgetId, this);
      } else {
        config = new WidgetConfiguration(settings, widgetId, this);
      }

      if (settings.getBoolean("tts"+widgetId, false) && this.ttsengine == null) {
        ttsengine = new TextToSpeech(this, null);
      }

      needsLocation = config.isAutomatiSelection() || needsLocation;

      if (smallIds.contains(widgetId)) {
        config.setWidgetSize(WidgetConfiguration.WIDGET_SIZE_SMALL, settings);
      } else if (ballIds.contains(widgetId)) {
        config.setWidgetSize(WidgetConfiguration.WIDGET_SIZE_BALL, settings);
        RemoteViews remoteViews = config.getRemoteViews();
        remoteViews.setImageViewBitmap(R.id.widgetmain, 
            BallGraphics.getStaleGraphics(null,  config.getTextColor()));
        manager.updateAppWidget(widgetId, remoteViews);
      } else { 
       config.setWidgetSize(WidgetConfiguration.WIDGET_SIZE_NORMAL,settings);
      }
      widgetConfigurations.put(widgetId, config);
    }
    Log("Found "+widgetConfigurations.size()+" active widgets");
  }

  private void handeOnStart(Intent intent, int startId ) {
    if (intent == null) {
      // Bulk start by the OS, ignore.
      return;
    }
    if (intent.getBooleanExtra("updateLauncher", false)) {
      SharedPreferences settings = PreferenceManager.getDefaultSharedPreferences(getBaseContext());
      String launcher = 
          ConnectionPolicy.findLauncher(this, this.getClass().getPackage().getName());
      SharedPreferences.Editor edit = settings.edit();
      edit.putString("launcher", launcher);
      edit.commit();
      this.launcher = launcher;
      Log("Launcher set to"+launcher);
    }
    if (intent.hasExtra(AppWidgetManager.EXTRA_APPWIDGET_ID)) {
      widgetProviderOnReceive(this, intent);
    }
  }
  private void widgetProviderOnReceive(Context context, Intent intent) {
    String action = intent.getAction();
    Log("Receive intent: " + action);
    int widgetId = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, 
                                      AppWidgetManager.INVALID_APPWIDGET_ID);
    if (widgetId !=  AppWidgetManager.INVALID_APPWIDGET_ID) {
      if (action.equals(UpdateServiceBroadcastReceiver.ACTION_WIDGET_TOUCH)) { 
        touchWidget(widgetId);
      } else if (action.equals(UpdateServiceBroadcastReceiver.ACTION_WIDGET_TOUCH_LEFT)) {
        changeStopIndex(widgetId, -1);
      } else if (action.equals(UpdateServiceBroadcastReceiver.ACTION_WIDGET_TOUCH_RIGHT)) {
       changeStopIndex(widgetId, 1);
      } else if (action.equals(UpdateServiceBroadcastReceiver.ACTION_WIDGET_TOUCH_MIDDLE)) {
        // linkTouch(widgetId); Disable this for now. 
        touchWidget(widgetId);
      } else if (action.equals(UpdateServiceBroadcastReceiver.ACTION_UPDATE_WIDGET)) {
        WidgetConfiguration config = getWidgetConfiguration(widgetId);
        if (config instanceof HomeWidgetConfiguration) {
          HomeWidgetConfiguration homeConfig = (HomeWidgetConfiguration)config;
          homeConfig.setManualFrom(Long.parseLong(intent.getStringExtra("sid")));
        }
      }
    }
  }

  public int onStartCommand(Intent intent, int flags, int startId) {
    handeOnStart(intent, startId);
    return Service.START_STICKY;
  }

  public void unregisterReceiver(Context context) {
     if(receiver != null) {
       try{
         context.unregisterReceiver( receiver);
       } catch (Exception e) {
         Log.w(LOGTAG,"receiver not registered exception");
       }
       receiver = null;
     }
     if(UpdateService.locationListener != null) {
       try{
         locationListener.stop();
       } catch (Exception e) {
         Log.w(LOGTAG,"Location unregister exception");
       }
       locationListener = null;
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

  public void setStaleMessages(String line1, String text, boolean isFinal) {
    for (WidgetConfiguration config : widgetConfigurations.values())
      setStaleMessages(config, line1, text, isFinal);
  }

  public void setStaleMessages(WidgetConfiguration config,String line1, String text, boolean isFinal) {
    if (config.errorMessageSet) return;
    if (idleTextMessage != null) {
      text = idleTextMessage;
    }

    config.line1 = line1;
    config.line2 = text;
    config.minLine = "";

    AppWidgetManager manager = AppWidgetManager.getInstance(this);
    RealtimeWidgetGenericProvider.setAllWidgetViews(this, config.getRemoteViews(), config, null);
    manager.updateAppWidget(config.getID(), config.views);
    config.staleMessageSet = isFinal;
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

  private void setLine1(WidgetConfiguration config, String line1) {
    config.line1 = line1;
    if (!config.isBall()) {
      config.getRemoteViews().setTextViewText(R.id.widgetline1, config.line1);
    } else {
      config.getRemoteViews().setImageViewBitmap(R.id.widgetmain,
          BallGraphics.getStaleGraphics(config.line1, config.getTextColor()));
    }
  }

  private void setLine2(WidgetConfiguration config, String line2) {
    config.line2 = line2;
    if (!config.isBall()) {
      config.views.setTextViewText(R.id.widgettext, config.line2);
    }
  }

  public void setErrorMessages( WidgetConfiguration config,String line1, String text) {
    RemoteViews remoteViews = config.getRemoteViews();
    AppWidgetManager manager = AppWidgetManager.getInstance(this);
    if (config.getWidgetSize() != WidgetConfiguration.WIDGET_SIZE_BALL) {
      config.views.setTextViewText(R.id.widgetline1, line1);
      config.views.setTextViewText(R.id.widgettext, text);
      config.views.setTextViewText(R.id.widgetmin, "");
    } else {
      remoteViews.setImageViewBitmap(R.id.widgetmain, BallGraphics.getErrorGraphics(line1));
    }
    manager.updateAppWidget(config.getID(), remoteViews);
  }

  private static void sendDebugTrace(StackTraceElement[] e,String additional) {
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

  private boolean continueWithAutomaticUpdate(WidgetConfiguration config, long time,
      boolean isStale) {
    int testResult = ConnectionPolicy.shouldConnectNow(getApplicationContext(), launcher);
    boolean noNetwork = testResult == ConnectionPolicy.NO_NETWORK_INFO;
    boolean wrongActivity = testResult == ConnectionPolicy.ACTIVIY_ERROR;

    if(!config.needUpdate(time)) {
      return false;
    }

    if (!config.staleMessageSet && !config.errorMessageSet && isStale) {
      if (!batteryOK) {
        setStaleMessages(config, (String)getResources().getText(R.string.batteryLow),
            (String)getResources().getText(R.string.clickToUpdate), true);
      } else if(noNetwork) {
        setErrorMessages(config, (String)getResources().getText(R.string.netError),
            (String)getResources().getText(R.string.netErrorHelper));
      }
    }
    // Log(String.format("%s %s %s %s", wrongActivity, batteryOK, noNetwork, screenOn));
    return !wrongActivity && batteryOK && !noNetwork && screenOn;
  }

  public void runUpdate() {
    final long time = System.currentTimeMillis();

    if (automaticUpdate) {
      if (UpdateService.this.isInBackgroundMode  && 
          !ConnectionPolicy.isActive(UpdateService.this, launcher)) {
        return;
      } else if(UpdateService.this.isInBackgroundMode  && 
                ConnectionPolicy.isActive(UpdateService.this, launcher)){ 
        /* return to normal mode */
        disableTimer();
        initTimer(UpdateService.this, UpdateService.STANDARD_REFRESH_DELAY, 
            UpdateService.STANDARD_REFRESH_DELAY);
      }
    }

    isInBackgroundMode = false;
    boolean autoUpdateTimeout = autoTimeOut(time);
    boolean runAutomaticUpdate = false;

    ContentLoader c = new ContentLoader(false);
    final ContentLoader c2 = new ContentLoader(false);

    int staleWidgets = 0;
    /* per widget loop starts here */
    for (Integer id : widgetConfigurations.keySet()) {
      WidgetConfiguration config = widgetConfigurations.get(id);
      boolean isStale = config.isStale(time);
      if (isStale) staleWidgets++;

      if (!UpdateService.this.automaticUpdate || autoUpdateTimeout ) {
        if (isStale) {
          setStaleMessages(config,(String)getBaseContext().getResources().getText(R.string.manually),
              (String)getBaseContext().getResources().getText(R.string.clickToUpdate), true);
        }
        continue;
      }

      // Automatic update sequence.
      runAutomaticUpdate = continueWithAutomaticUpdate(config, time, isStale);
      if (runAutomaticUpdate) {
        if(isStale) {
          setLine1(config, touchMsg[0]);
          if (this.idleTextMessage != null)
            setLine2(config,  idleTextMessage);
          appWidgetManager.updateAppWidget(id, config.views);
        }

        if (autoUpdateThread == null) {
          // Run in first thread.
          final WidgetConfiguration config2 = widgetConfigurations.get(id);
          autoUpdateThread = new Thread() { public void run() {
            config2.runUpdate = time;
            if (performJSONUpdate(c2,config2, appWidgetManager, true, time)) {
              config2.errorMessageSet = false;
              config2.staleMessageSet = false;
            }
            autoUpdateThread = null;
          }};
          autoUpdateThread.start();
        } else {
          config.runUpdate = time;
          if (performJSONUpdate(c,config, appWidgetManager,true,time)) {
            config.staleMessageSet = false;
            config.errorMessageSet = false;
          }
        }
      }
    } /* per widget loop stops here */


    boolean isGlobalStale = (staleWidgets == widgetConfigurations.size());

    if (!runAutomaticUpdate && isGlobalStale) { //every widget has gone stale!
      isInBackgroundMode = true;
      disableTimer();
      if (!automaticUpdate) {
        setStaleMessages((String)getBaseContext().getResources().getText(R.string.manually),
            (String)getBaseContext().getResources().getText(R.string.clickToUpdate),true);
      }  else {
        initTimer(UpdateService.this, UpdateService.BACKGROUND_REFRESH_DELAY,
            UpdateService.BACKGROUND_REFRESH_DELAY);
      }
    }

    if (autoUpdateThread != null) {
      try { autoUpdateThread.join(); } catch (Exception e) {};
    }
    c.shutdown();
    c2.shutdown();
  }

  private void saveMessageToConfig(String msg, String url) {
    SharedPreferences settings = PreferenceManager.getDefaultSharedPreferences(getBaseContext());
    SharedPreferences.Editor edit = settings.edit();

    if( msg != null)
      edit.putString("msg", msg);
    if( url != null)
      edit.putString("url", url);
    edit.commit();
  }

  private boolean proceedAfterLocationChecks(WidgetConfiguration config, boolean automatic) {
    boolean isStale = config.isStale(System.currentTimeMillis());
    // Check our location.
    if (locationListener != null && locationListener.isLocationEnabled() ){
      if (locationListener.isStale()) {
        locationListener.manualRefresh();
      }
      if (locationListener.newLocationAvailable(config.lastLocationUpdate())){
        config.feedPostion(locationListener.getLat(), locationListener.getLng(), 
            locationListener.getAccuracy(), locationListener.getLastLocationUpdate());
        config.getRemoteViews();
      }
    }

    // Fail in automatic mode.
    if (config.isFurtherThan(minDistance) && automatic && isStale) {
      config.line1 = (String)getResources().getText(R.string.tooFar1);
      config.minLine = "";
      config.line2 = idleTextMessage != null ? idleTextMessage : 
          (String)getResources().getText(R.string.tooFar2);
      config.setDataAge(UpdateService.STALE_TIMEOUT);
      config.updated();
      config.errorMessageSet = true;
      return false;
    }

    // Fail for homewidgets.
    if (config.locationIsStale() && config instanceof HomeWidgetConfiguration) {
      config.line1 = (String)getResources().getText(R.string.locationError);
      config.minLine = ""; 
      config.line2 = (String)getResources().getText(R.string.locationErrorHelper);
      config.setDataAge(UpdateService.STALE_TIMEOUT-10000);
      config.errorMessageSet = true;
      config.updated();
      return false;
    }
    return true;
  }

  public boolean performJSONUpdate(ContentLoader c,
      WidgetConfiguration config, AppWidgetManager appWidgetManager, 
      boolean automatic, long start) {

    int widgetId = config.getID(); 
    boolean setAnyWay = false;
    boolean success = false;
    int scale = this.ballScale;

    boolean update = proceedAfterLocationChecks(config, automatic);

    if (update) {
      HashMap<String,String> params = new HashMap<String,String>();
      // Store our current stopindex.
      int lookupStopIndex = config.getLocationIndex();
      config.sendMessage(params, config.getID(), config.getLocationIndex());
      deviations.sendMessage(params, config.getID(), config.getLocationIndex());
      String url;

      if(config instanceof HomeWidgetConfiguration) {
        url = ContentExtractors.buildURL(params, UpdateService.getTripURL()); 
      } else {
        url = ContentExtractors.buildURL(params, UpdateService.getRealtimeURL());
      }
      Log.i(LOGTAG, "Loading from url:"+url);
      String data = c.loadUrl(url);
      // In case we are superseeded by another request, abort here.
      if (lookupStopIndex != config.getLocationIndex()) return false;
      if (start < config.runUpdate) return false; 

      if (data != null && data.length() > 0) {
        try {
          JSONObject j = new JSONObject(data);

          if (ballAutoScale &&  j.has("scale")) {
            this.lastOKScale =  j.getInt("scale");
          }

          if (j.has("url") ) {
            openURL = j.getString("url");
          } else {
            openURL = null;
          }

          if (j.has("msg") ) {
            idleTextMessage = j.getString("msg");
            if (messageFromConfig) {
              saveMessageToConfig(this.idleTextMessage, this.openURL);
              messageFromConfig = false;
            }
          } else {
            idleTextMessage = null;
          }

          deviations.parseMessage(j,config.getID(),config.getLocationIndex(), this);
          config.parseMessage(j, config.getID(),config.getLocationIndex(), this);

          if (j.has("secs") && config.useSeconds()) {
            int secs = ContentExtractors.toSeconds(config.minLine);
            config.counter = new ServiceThreads.SecThread(appWidgetManager, config, secs, this);
          }
          config.updated();
          success = true;

        } catch (JSONException e) {
          Log.e(LOGTAG, e.toString());
        }
      }
    }

    if(!success && !config.errorMessageSet) {
      config.line1 = (String)getResources().getText(R.string.offline);
      config.minLine = "";
      config.line2 = (String)getResources().getText(R.string.offlineMsg);
      config.errorMessageSet = true;
      config.setDataAge(STALE_TIMEOUT - 5000);
      setAnyWay = true;
    }

    if (config.getWidgetSize() != WidgetConfiguration.WIDGET_SIZE_BALL) {
      if (success || setAnyWay) {
        RealtimeWidgetGenericProvider.setAllWidgetViews(this, config.getRemoteViews(), config, null);
      }
      if (success) {
        config.touchCount = 0;
        if(scrollThread != null)  
          scrollThread.setRunning(false);
      }
    } else {
      if (setAnyWay) {
        config.views.setImageViewBitmap(R.id.widgetmain, BallGraphics.getErrorGraphics(config.line1));
      } else {
        if(ballAutoScale) scale = this.lastOKScale;
        config.views.setImageViewBitmap(R.id.widgetmain,
            BallGraphics.drawGraphics(config.minLine, config.line1, scale, 
                                      config.getTextColor()));
      }
    }

    try{
      if (config.counter!= null) config.counter.start();
    } catch(Exception e){

    }

    appWidgetManager.updateAppWidget(widgetId, config.views);
    return success;
  }

  public TextToSpeech getTtsengine() {
    return ttsengine;
  }


  public void stopAllThreads() {
    if (scrollThread != null)
      scrollThread.setRunning(false);

    for (WidgetConfiguration c : this.widgetConfigurations.values()) {
      if (c.counter != null)
        c.counter.setRunning(false);
    }
  }

  public void changeStopIndex(int widgetId, int translate) {
    WidgetConfiguration config = widgetConfigurations.get(widgetId);
    if (config.hasMultipleLocations()) {
      if ((config.isLeftSelect() && translate==-1) || (config.isRightSelect() && translate==1) ) {
        if (locationListener!= null) 
          config.translateLocationIndexByOffset(translate, locationListener.getLat(), locationListener.getLng());
        else
          config.translateLocationIndexByOffset(translate, 0.0, 0.0);
 
        disableTimer();
        initTimer(this);
      }
    }
    widgetTouchedEvent(widgetId);
  }


  public void touchWidget(int id){
    if (UpdateService.mInstance == null) {
      Intent i = new Intent(this, UpdateService.class);
      stopService(i);
      Intent is = new Intent(this, UpdateService.class);
      startService(is);
    } else {
       // Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse("market://search?q=pname:"+pname));
       // i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
      widgetTouchedEvent(id);
    }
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

    if (scrollThread != null)
      scrollThread.setRunning(false);

    boolean isStale = config.isStale(lastTouched);
    RemoteViews remoteViews = config.getRemoteViews();

    if (isStale) {
      if (config.clicked(lastTouched) && config.runUpdate == 0 || 
          (lastTouched-config.runUpdate) > UpdateService.UPDATE_TRY_AGAIN) {
        config.runUpdate = lastTouched;
        config.touchCount = 1;
        config.line1 = UpdateService.touchMsg[0];
        if (!config.isBall()) {
          config.views.setTextViewText(R.id.widgettag, config.getName());
          config.views.setTextViewText(R.id.widgetline1, config.line1);
        } else {
          config.views.setImageViewBitmap(R.id.widgetmain,
              BallGraphics.getStaleGraphics(config.line1, config.getTextColor()));
        }
        manager.updateAppWidget(config.getID(), config.views);
        ServiceThreads.UpdateThread u = new ServiceThreads.UpdateThread(config, manager, this);
        u.start();
      } else {
        config.touchCount++;
        String msg =touchMsg[config.touchCount % touchMsg.length];

        if( config.touchCount > 18 && this.ttsengine != null) {
          ttsengine.speak(msg, TextToSpeech.QUEUE_FLUSH, null);
        }
        config.line1 = msg;
        if (!config.isBall()) {
          config.views.setTextViewText(R.id.widgetline1, config.line1);
        } else {
          config.views.setImageViewBitmap(R.id.widgetmain,
              BallGraphics.getStaleGraphics(config.line1, config.getTextColor()));
        }
        manager.updateAppWidget(id, remoteViews);
      }
    } else { /*Widget is not stale!*/
      if (config.isFastClick(lastTouched) ) {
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

    if (!startConfigure && config.getWidgetSize() != WidgetConfiguration.WIDGET_SIZE_BALL) {
      scrollThread = new ServiceThreads.ScrollThread(manager, config, UpdateService.this);
      scrollThread.start();
    } 
  }

  @Override
  public IBinder onBind(Intent intent) {
    return null;
  }

  public static void widgetDeleted( int id ) {
    if (mInstance != null) {
      mInstance.widgetConfigurations.remove(id);
      if (mInstance.widgetConfigurations.size() == 0) {
        mInstance.stopSelf();
      }
    }
  }

  public boolean hasLocation() {
    return locationListener != null && locationListener.getLat() != 0.0;
  }

  public SLLocationListener getLocationListener() {
    return locationListener;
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

  public static int getAPIVersion(){
    return API_VERSION;
  }

  public String getIdleTextMessage() {
    return idleTextMessage;
  }

  public List<Integer> getAllWidgetKeys() {
    ArrayList<Integer> list = new ArrayList<Integer>();
    list.addAll(widgetConfigurations.keySet());
    return list;
  }
  public WidgetConfiguration getWidgetConfiguration(int id) {
    return widgetConfigurations.get(id);
  }

  public boolean isAtHomeScreen() {
    return ConnectionPolicy.isActive(this, launcher);
  }

  public int getScrollSpeed() {
    return scrollSpeed;
  }
  private static void Log(String str) {
    Log.i(LOGTAG, str);
  }

  private boolean autoTimeOut(long time) {
    return (time-lastTouched) > AUTOUPDATE_TIMEOUT;
  }

  public void setScreenOn(boolean screenOn) {
    this.screenOn = screenOn;
  }

  public boolean isBatteryOK() {
    return batteryOK;
  }

  public boolean isAutomatic() {
    return this.automaticUpdate;
  }

  //testing only.
  public static void setInstance(UpdateService service) {
    mInstance = service;
  }

  public static UpdateService getInstance() {
    return mInstance;
  }

  public void setBatteryOK(boolean batteryOK) {
    this.batteryOK = batteryOK;
  }

}
