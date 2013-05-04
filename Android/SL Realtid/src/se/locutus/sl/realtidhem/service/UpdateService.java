package se.locutus.sl.realtidhem.service;

import java.net.SocketException;
import java.net.UnknownHostException;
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

import se.locutus.proto.Messages.RequestData;
import se.locutus.proto.Messages.RequestType;
import se.locutus.proto.Messages.ResponseData;
import se.locutus.sl.realtidhem.DeviationMessageFilter;
import se.locutus.sl.realtidhem.R;
import se.locutus.sl.realtidhem.SLLocationListener;
import se.locutus.sl.realtidhem.config.HomeWidgetConfiguration;
import se.locutus.sl.realtidhem.config.WidgetConfiguration;
import se.locutus.sl.realtidhem.service.ServiceThreads.SecThread;
import se.locutus.sl.realtidhem.util.BallGraphics;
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
import android.os.IBinder;
import android.preference.PreferenceManager;
import android.speech.tts.TextToSpeech;
import android.util.Log;
import android.widget.RemoteViews;

public class UpdateService extends Service {
  public static boolean ENABLE_LOG = false;
  public static final String REMOTE_HOST = "anka.locutus.se";
  public static final String URL = "http://" + REMOTE_HOST + "/";
  public static final int REMOTE_UDP_PORT = 1194;

  private static final String LOGTAG = UpdateService.class.getSimpleName();
  public static final int STALE_TIMEOUT = 51000;
  public static final int STALE_SECONDS = 30000;

  public static final long UPDATE_TIMEOUT = 28000;
  private static final int UPDATE_METHOD_AUTOMATIC = 0;

  public static final int STANDARD_REFRESH_DELAY = 35000;
  public int BACKGROUND_REFRESH_DELAY = 15000;
  public int WAKE_START_DELAY = 4 * 1000;
  private int AUTOMATIC_UPDATE_TIMEOUT = 5*60*1000;
  public static int TEMPORARY_LOCK_TIME = 5*60*100;
  private static final int STANDARD_START_DELAY = 1000;
  private static final int UPDATE_TRY_AGAIN = 14000;
  public static final int CLICK_DELAY = 1000;

  public static int API_VERSION = -1;

  private static SLLocationListener locationListener;
  public static String[] touchMsg; 

  private Timer updateTimer;
  private MyTask updateTask; 

  private String locale;
  private String openURL;

  protected boolean automaticUpdate = false;
  private boolean needsLocation = false;
  private boolean ballAutoScale = true;
  private boolean isInBackgroundMode = false;

  private int scrollSpeed = 100;
  private int ballScale = 60;
  private int minDistance = 5000;
  private int lastOKScale = ballScale;

  private TextToSpeech ttsengine = null;

  private String idleTextMessage = null;
  private String usedURL = null;
  private boolean messageFromConfig = true;

  private long lastTouched;

  private static UpdateService mInstance;
  private DeviationMessageFilter deviations;
  private AppWidgetManager appWidgetManager;
  private Thread autoUpdateThread;
  private ServiceThreads.ScrollThread scrollThread;
  private UdpProtoSocket udpProtoSocket;
  protected UpdatePolicy updatePolicy;

  @SuppressLint("UseSparseArrays")
  protected HashMap<Integer, WidgetConfiguration> widgetConfigurations = 
      new HashMap<Integer, WidgetConfiguration>();

  @Override
  public void onCreate() {
    super.onCreate();
    BallGraphics.init();

    if (mInstance != null)
      Log("Service instance replaced!");

    mInstance = this;
    touchMsg = getResources().getStringArray(R.array.updateTryManual);
    usedURL = URL+"F?sid=";
    appWidgetManager =  AppWidgetManager.getInstance(this);

    SharedPreferences settings = PreferenceManager.getDefaultSharedPreferences(getBaseContext());

    WAKE_START_DELAY = (int)(getAndVerifyFloatFromSettings(settings,"unlockUpdateDelay", 4.4f)* 1000);
    BACKGROUND_REFRESH_DELAY = (int)(getAndVerifyFloatFromSettings(settings,"backgroundUpdateCheck", 15f)* 1000);
    TEMPORARY_LOCK_TIME = (int)(getAndVerifyFloatFromSettings(settings,"tempLockTime", 5.0f)* 60*1000);
    AUTOMATIC_UPDATE_TIMEOUT = (int)(getAndVerifyFloatFromSettings(settings, "automaticUpdateTimeout", 5.0f)* 60*1000);

    ENABLE_LOG = settings.getBoolean("debugMode", false);

    idleTextMessage = settings.getString("msg", null);
    openURL = settings.getString("url", null);

    Locale locale;
    if (settings.contains("locale")) {
      this.locale = settings.getString("locale", "sv");
      locale = new Locale(this.locale);
      Locale.setDefault(locale);
      android.content.res.Configuration config = new android.content.res.Configuration();
      config.locale = locale;
      getBaseContext().getResources().updateConfiguration(config,
            getBaseContext().getResources().getDisplayMetrics());
    } else {
      this.locale = "sv";
      locale = new Locale(this.locale);
    }

    ballScale = getAndVerifyIntFromSettings(settings, "ballScale", 60);
    ballAutoScale = settings.getBoolean("ballAutoScale", false);
    minDistance = 1000 * getAndVerifyIntFromSettings(settings, "minDistance", 5);
    int method = getAndVerifyIntFromSettings(settings, "updateMethod", 1);
    automaticUpdate = (method == UPDATE_METHOD_AUTOMATIC);
    scrollSpeed = getAndVerifyIntFromSettings(settings, "scrollSpeed", 100);
    lastTouched = System.currentTimeMillis();

    PackageInfo pInfo = null;
    try {
      pInfo = getPackageManager().getPackageInfo(getPackageName(), PackageManager.GET_META_DATA);
    } catch (NameNotFoundException e) {
      e.printStackTrace();
    }
    API_VERSION = pInfo.versionCode;

    countWidgets(settings);
    deviations = new DeviationMessageFilter(this,settings);

    if (widgetConfigurations.size() == 0) {
      Log("No confirmed ids, shutting down service");
      UpdateService.this.disableTimer("No widgets");
      stopSelf();
      return;
    }

    if (this.ttsengine != null) {
      if (this.ttsengine.isLanguageAvailable(locale) == TextToSpeech.LANG_NOT_SUPPORTED) {
        this.locale = "en";
        this.ttsengine.setLanguage(Locale.US);
      } else {
        this.ttsengine.setLanguage(locale);
      }
    }

    unregisterReceiver();
    String launcher = settings.getString("launcher", null);
    Log("Service created lLoaded launcher: " + launcher);
    updatePolicy = new UpdatePolicy(this, launcher, WAKE_START_DELAY, BACKGROUND_REFRESH_DELAY);

    if (automaticUpdate) {
      registerReceiver(updatePolicy, new IntentFilter(Intent.ACTION_BATTERY_LOW));
      registerReceiver(updatePolicy, new IntentFilter(Intent.ACTION_BATTERY_OKAY));
    }
    registerReceiver(updatePolicy, new IntentFilter(Intent.ACTION_SCREEN_ON));
    registerReceiver(updatePolicy, new IntentFilter(Intent.ACTION_SCREEN_OFF));
    initTimer();

    locationListener = new SLLocationListener();
    if (needsLocation)
       locationListener.start(this);

    if (settings.getBoolean("udpMode", false)) {
      try {
        udpProtoSocket = new UdpProtoSocket(REMOTE_HOST, REMOTE_UDP_PORT);
      } catch (SocketException e) {
        e.printStackTrace();
        udpProtoSocket = null;
      } catch (UnknownHostException e) {
        e.printStackTrace();
        udpProtoSocket = null;
      }
    }
  }

  private class MyTask extends TimerTask {
    private final boolean automaticUpdate;
    public MyTask(boolean automaticUpdate) {
      this.automaticUpdate = automaticUpdate;
    }
    @Override
    public void run() {
      try {
        Log("Timer triggered in " + automaticUpdate);
        if (this.automaticUpdate)
          runAutomaticUpdate();
        else 
          runManualUpdate();
      } catch (Exception e) {
        sendDebugTrace(e.getStackTrace(),"Timer:"+e.toString()+e.getMessage()+" version:"+API_VERSION);
        e.printStackTrace();
      }
    }
  }

  private int getAndVerifyIntFromSettings(SharedPreferences settings, String key, int defaultValue) {
    int value = defaultValue;
    try {
      value = Integer.parseInt(settings.getString(key, String.valueOf(defaultValue)));
    } catch (Exception e) {
      SharedPreferences.Editor edit  = settings.edit();
      edit.remove(key);
      edit.commit();
    }
    return value;
  }

  public static float getAndVerifyFloatFromSettings(SharedPreferences settings, String key,
      float defaultValue) {
    float value = defaultValue;
    try {
      value = Float.parseFloat(settings.getString(key, String.valueOf(defaultValue)));
    }catch (Exception e) {
      SharedPreferences.Editor edit  = settings.edit();
      edit.remove(key);
      edit.commit();
    }
    return value;
  }

  public boolean useAutomaticUpdate() {
    return automaticUpdate && !autoTimeOut(System.currentTimeMillis());
  }

  public void initTimer() {
    initTimer(STANDARD_START_DELAY, STANDARD_REFRESH_DELAY);
  }

  public void initTimer(int startDelay, int triggerDelay) {
    if (updateTimer != null) {
      disableTimer("Reinit");
    }
    updateTimer = new Timer();
    updateTask = new MyTask(useAutomaticUpdate());
    updateTimer.scheduleAtFixedRate(updateTask, startDelay, triggerDelay);
    stopAllThreads();
    Log("Timer started");
  }

  public void disableTimer(String reason) {
    if (updateTimer != null) {
      updateTimer.cancel();
      updateTimer.purge();
      updateTimer = null;
    }
    stopAllThreads();
    Log("Timer disabled: " + reason);
  }

  public static int activeWidgets() {
    if (mInstance == null)
      return 0;

    return mInstance.widgetConfigurations.size();
  }

  private void verifyWidgetIds(SharedPreferences settings, int[] ids, Set<Integer> verifiedSet) {
    for (int i = 0; i<ids.length; i++) {
      if (settings.getBoolean("configurationOK"+ids[i], false)) {
        verifiedSet.add(ids[i]);
      }
    }
  }

  protected int[] getWidgets(Class<?> widgetType) {
    AppWidgetManager manager = AppWidgetManager.getInstance(this);
    return manager.getAppWidgetIds(new ComponentName(this, widgetType));
  }

  private void countWidgets(SharedPreferences settings) {
    AppWidgetManager manager = AppWidgetManager.getInstance(this);

    HashSet<Integer> smallIds = new HashSet<Integer>();
    HashSet<Integer> ballIds = new HashSet<Integer>();
    HashSet<Integer> homeIds = new HashSet<Integer>();
    HashSet<Integer> allIds = new HashSet<Integer>();

    verifyWidgetIds(settings, getWidgets(SLRealtidWidget.class), allIds);
    verifyWidgetIds(settings, getWidgets(SLRealtidWidgetSmall.class), smallIds);
    verifyWidgetIds(settings, getWidgets(SLRealtidWidgetBall.class), ballIds);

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
    UpdatePolicy updatePolicy = this.updatePolicy;
    if (updatePolicy != null && intent.getBooleanExtra("updateLauncher", false)) {
      SharedPreferences settings = PreferenceManager.getDefaultSharedPreferences(getBaseContext());
      String launcher =  updatePolicy.getAndSetLauncher();
      SharedPreferences.Editor edit = settings.edit();
      edit.putString("launcher", launcher);
      edit.commit();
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
      if (action.equals(RealtimeWidgetGenericProvider.ACTION_WIDGET_TOUCH)) { 
        touchWidget(widgetId);
      } else if (action.equals(RealtimeWidgetGenericProvider.ACTION_WIDGET_TOUCH_LEFT)) {
        changeStopIndex(widgetId, -1);
      } else if (action.equals(RealtimeWidgetGenericProvider.ACTION_WIDGET_TOUCH_RIGHT)) {
       changeStopIndex(widgetId, 1);
      } else if (action.equals(RealtimeWidgetGenericProvider.ACTION_WIDGET_TOUCH_MIDDLE)) {
        // linkTouch(widgetId); Disable this for now. 
        touchWidget(widgetId);
      } else if (action.equals(RealtimeWidgetGenericProvider.ACTION_UPDATE_WIDGET)) {
        WidgetConfiguration config = getWidgetConfiguration(widgetId);
        if (config instanceof HomeWidgetConfiguration) {
          HomeWidgetConfiguration homeConfig = (HomeWidgetConfiguration)config;
          homeConfig.setManualFrom(Long.parseLong(intent.getStringExtra("sid")));
        }
      }
    }
  }

  @Override
  public int onStartCommand(Intent intent, int flags, int startId) {
    handeOnStart(intent, startId);
    return Service.START_STICKY;
  }

  public void unregisterReceiver() {
     if(updatePolicy != null) {
       try{
         unregisterReceiver(updatePolicy);
       } catch (Exception e) {
         Log.w(LOGTAG,"receiver not registered exception");
       }
       updatePolicy = null;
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
    unregisterReceiver();
    disableTimer("Service destroyed");
    if (ttsengine != null) {
      ttsengine.stop();
      ttsengine.shutdown();
      ttsengine = null;
    }
    mInstance = null;
  }

  public boolean allWidgetsAreStale() {
    long time = System.currentTimeMillis();
    for (WidgetConfiguration c : widgetConfigurations.values()) {
      if (!c.isStale(time))
        return false;
    }
    return true;
  }

  public void setStaleMessages(CharSequence line1, CharSequence text, boolean isFinal) {
    for (WidgetConfiguration config : widgetConfigurations.values()) {
      setStaleMessages(config, line1, text, isFinal);
    }
  }

  public void setStaleMessages(WidgetConfiguration config, CharSequence line1, CharSequence text,
      boolean isFinal) {
    if (config.errorMessageSet) return;
    if (idleTextMessage != null) {
      text = idleTextMessage;
    }

    config.line1 = (String)line1;
    config.line2 = (String)text;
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

  void setLine1(WidgetConfiguration config, String line1) {
    config.line1 = line1;
    if (!config.isBall()) {
      config.getRemoteViews().setTextViewText(R.id.widgetline1, config.line1);
    } else {
      config.getRemoteViews().setImageViewBitmap(R.id.widgetmain,
          BallGraphics.getStaleGraphics(config.line1, config.getTextColor()));
    }
  }

  public void setErrorMessages(WidgetConfiguration config, CharSequence line1, CharSequence text) {
    AppWidgetManager manager = AppWidgetManager.getInstance(this);
    config.line1 = (String)line1;
    config.line2 = (String)text;
    config.minLine = "";
    config.errorMessageSet = true;
    RealtimeWidgetGenericProvider.setAllWidgetViews(this, config.getRemoteViews(), config, null);
    manager.updateAppWidget(config.getID(), config.getRemoteViews());
  }

  private void sendDebugTrace(StackTraceElement[] e,String additional) {
    ContentLoader c = getNewContentLoader();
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

  protected boolean continueWithAutomaticUpdate(WidgetConfiguration config, long time,
      boolean isStale, UpdatePolicy.UpdatePolicyResults policyCheck) {
    if(!config.needUpdate(time)) {
      return false;
    }

    if (policyCheck != UpdatePolicy.UpdatePolicyResults.GO_AHEAD) {
      CharSequence[] message = updatePolicy.getMessagesForResult(policyCheck);
      if (policyCheck.error) {
        this.setErrorMessages(config, message[0], message[1]);
      } else if (isStale && !config.staleMessageSet) {
        this.setStaleMessages(config, message[0], message[1], policyCheck.finalStale);
      }
      Log("Not running automatic update because: " + policyCheck);
      return false;
    }
    return true;
  }

  protected void runManualUpdate() {
    // FIXME: We might trigger this even in automatic mode :(
    final long time = System.currentTimeMillis();
    int staleWidgets = 0;

    for (Integer id : widgetConfigurations.keySet()) {
      WidgetConfiguration config = widgetConfigurations.get(id);
      if (config.isStale(time)) {
        staleWidgets++;
        setStaleMessages(config, getBaseContext().getResources().getText(R.string.manually),
            getBaseContext().getResources().getText(R.string.clickToUpdate), true);
      }
    }
    if (staleWidgets == widgetConfigurations.size()) {
      // Every widget is stale in manual mode, disable timer and go to sleep.
      disableTimer("Manual: Every widget stale");
    }
  }

  protected void runAutomaticUpdate() {
    final long time = System.currentTimeMillis();
    updatePolicy.prepareUpdate();

    if (isInBackgroundMode) {
      if (updatePolicy.shouldUpdateNow(null) == UpdatePolicy.UpdatePolicyResults.ACTIVIY_ERROR) {
        return;
      } else { 
        disableTimer("Reset to background mode");
        initTimer(UpdateService.STANDARD_REFRESH_DELAY, UpdateService.STANDARD_REFRESH_DELAY);
      }
    }

    isInBackgroundMode = false;
    boolean autoUpdateTimeout = autoTimeOut(time);

    ContentLoader c = getNewContentLoader();
    ContentLoader c2 = getNewContentLoader();

    int staleWidgets = 0;
    for (Integer id : widgetConfigurations.keySet()) {
      WidgetConfiguration config = widgetConfigurations.get(id);
      boolean isStale = config.isStale(time);
      if (isStale) staleWidgets++;

      prepareToUpdate(config, time);
      UpdatePolicy.UpdatePolicyResults policyCheck = updatePolicy.shouldUpdateNow(config);

      if (autoUpdateTimeout && policyCheck == UpdatePolicy.UpdatePolicyResults.GO_AHEAD) {
        if (isStale) {
          setStaleMessages(config, getBaseContext().getResources().getText(R.string.manually),
              getBaseContext().getResources().getText(R.string.clickToUpdate), true);
        }
        continue;
      }

      if (continueWithAutomaticUpdate(config, time, isStale, policyCheck)) {
        executeMultithreadUpdate(config, time, c, c2);
        staleWidgets--; // Don't consider this widget stale anymore.
      }
    }

    if (staleWidgets == widgetConfigurations.size()) { //every widget has gone stale!
      isInBackgroundMode = true;
      disableTimer("Automatic: Every widget stale");
      if (updatePolicy.shouldUpdateNow(null) == UpdatePolicy.UpdatePolicyResults.ACTIVIY_ERROR) {
        initTimer(BACKGROUND_REFRESH_DELAY, BACKGROUND_REFRESH_DELAY);
      }
    }

    if (autoUpdateThread != null) {
      try { autoUpdateThread.join(); } catch (Exception e) {};
    }
    c.shutdown();
    c2.shutdown();
  }

  private void prepareToUpdate(WidgetConfiguration config, long startTime) {
    // Check our location.
    SLLocationListener locationListener = UpdateService.locationListener;
    if (locationListener != null && locationListener.isLocationEnabled() ){
      if (locationListener.isStale()) {
        locationListener.manualRefresh();
      }
      if (locationListener.newLocationAvailable(config.lastLocationUpdate())){
        config.feedPostion(locationListener.getLat(), locationListener.getLng(), 
            locationListener.getAccuracy(), locationListener.getLastLocationUpdate());
      }
    }
  }

  private void executeMultithreadUpdate(final WidgetConfiguration config, final long time,
      ContentLoader c, final ContentLoader c2) {
    if (autoUpdateThread == null) {
      // Run in first thread.
      autoUpdateThread = new Thread() { @Override
      public void run() {
        if (config.isStale(time)) {
          setLine1(config, touchMsg[0]);
          appWidgetManager.updateAppWidget(config.getID(), config.views);
        }
        if (loadData(c2, config, time)) {
          appWidgetManager.updateAppWidget(config.getID(), config.getRemoteViews());
        }
        autoUpdateThread = null;
      }};
      autoUpdateThread.start();
    } else {
      if (config.isStale(time)) {
        setLine1(config, touchMsg[0]);
        appWidgetManager.updateAppWidget(config.getID(), config.views);
      }
      if (loadData(c, config, time)) {
        appWidgetManager.updateAppWidget(config.getID(), config.getRemoteViews());
      }
    }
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

  protected boolean loadData(ContentLoader c, WidgetConfiguration config, long start) {
    if (udpProtoSocket != null) {
      return loadDataWithUdp(config, start);
    } else {
      return loadDataWithHttp(c, config, start);
    }
  }
  private ResponseData tryUdpFetchWithRetries(RequestData request, long timeout, int retries) {
    for (int i = 0; i < retries + 1; i++) {
      ResponseData data = udpProtoSocket.sendRequest(request, timeout);
      if (data == null) {
        RequestData pingRequest = RequestData.newBuilder()
            .setApi(API_VERSION)
            .setRequestType(RequestType.PING)
            .setId(Integer.MAX_VALUE)
            .build();
        if (udpProtoSocket.sendRequest(pingRequest, timeout) == null) {
          return null;
        }
      } else {
        return data;
      }
    }
    return null;
  }
  protected boolean loadDataWithUdp(WidgetConfiguration config, long start) {
    RequestData.Builder builder = RequestData.newBuilder()
        .setApi(API_VERSION)
        .setId(config.getID());
    // Store our current stopindex.
    int lookupStopIndex = config.getLocationIndex();

    config.sendMessage(builder, config.getID(), config.getLocationIndex());
    deviations.sendMessage(builder, config.getID(), config.getLocationIndex());

    ResponseData data = tryUdpFetchWithRetries(builder.build(), 2500, 1);
    // In case we are succeeded by another request, abort here.
    if (lookupStopIndex != config.getLocationIndex()) return false;
    if (start < config.runUpdate) return false; 

    // Data successfully loaded.
    boolean success = false;
    if (data != null) {
      if (data.hasUrl()) {
        openURL = data.getUrl();
      } else {
        openURL = null;
      }

      if (data.hasIdleMessage()) {
        idleTextMessage = data.getIdleMessage();
        if (messageFromConfig) {
          saveMessageToConfig(this.idleTextMessage, openURL);
          messageFromConfig = false;
        }
      } else {
        idleTextMessage = null;
      }

      deviations.parseMessage(data, config.getID(), config.getLocationIndex(), this);
      config.parseMessage(data, config.getID(), config.getLocationIndex(), this);
      config.updated();
      success = true;
    }
    postUpdateOperations(config, success);
    return true;
  }

  protected boolean loadDataWithHttp(ContentLoader c, WidgetConfiguration config, long start) {
    HashMap<String, String> params = new HashMap<String, String>();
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
    Log("Loading from url:"+url);
    String data = c.loadUrl(url);
    // In case we are succeeded by another request, abort here.
    if (lookupStopIndex != config.getLocationIndex()) return false;
    if (start < config.runUpdate) return false; 

    // Data successfully loaded.
    boolean success = false;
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
        config.updated();
        success = true;
      } catch (JSONException e) {
        Log(e.toString());
      }
    }
    postUpdateOperations(config, success);
    return true;
  }

  private void postUpdateOperations(WidgetConfiguration config, boolean success) {
    if(!success && !config.errorMessageSet) {
      config.line1 = (String)getResources().getText(R.string.offline);
      config.minLine = "";
      config.line2 = (String)getResources().getText(R.string.offlineMsg);
      config.errorMessageSet = true;
      config.setDataAge(STALE_TIMEOUT - 5000);
    }

    if (config.getWidgetSize() != WidgetConfiguration.WIDGET_SIZE_BALL) {
      RealtimeWidgetGenericProvider.setAllWidgetViews(this, config.getRemoteViews(), config, null);
    } else {
      if (!success) {
        config.views.setImageViewBitmap(R.id.widgetmain, BallGraphics.getErrorGraphics(config.line1));
      } else {
        int scale = ballAutoScale ? lastOKScale : ballScale;
        config.views.setImageViewBitmap(R.id.widgetmain,
            BallGraphics.drawGraphics(config.minLine, config.line1, scale, 
                                      config.getTextColor()));
      }
    }

    if(scrollThread != null)  
      scrollThread.setRunning(false);

    try{
      if (success) {
        config.touchCount = 0;
        if (config.counter!= null)
          config.counter.start();
      }
    } catch(Exception e){}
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
        SecThread secThread = config.counter;
        if (secThread != null) {
          secThread.setRunning(false);
          config.counter = null;
        }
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
      initTimer(STANDARD_REFRESH_DELAY, STANDARD_REFRESH_DELAY);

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
        manager.updateAppWidget(config.getID(), config.getRemoteViews());
        prepareToUpdate(config, lastTouched);
        ServiceThreads.UpdateThread u = new ServiceThreads.UpdateThread(config, manager, this);
        u.start();
      } else {
        config.touchCount++;
        String msg = touchMsg[config.touchCount % touchMsg.length];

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

  protected ContentLoader getNewContentLoader() {
    return ContentLoader.newContentLoader();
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

  public int getScrollSpeed() {
    return scrollSpeed;
  }
  public static void Log(String str) {
    if (ENABLE_LOG) {
      Log.i(LOGTAG, str);
    }
  }

  private boolean autoTimeOut(long time) {
    if (AUTOMATIC_UPDATE_TIMEOUT <= 0) return false;
    return (time-lastTouched) > AUTOMATIC_UPDATE_TIMEOUT;
  }

  /*public boolean isAutomatic() {
    return this.automaticUpdate;
  }*/

  //testing only.
  public static void setInstance(UpdateService service) {
    mInstance = service;
  }

  public static UpdateService getInstance() {
    return mInstance;
  }

  public int getMinDistance() {
    return minDistance;
  }

  public boolean isBackgroundMode() {
    return isInBackgroundMode;
  }

  public AppWidgetManager getAppWidgetManager() {
    return appWidgetManager;
  }
}
