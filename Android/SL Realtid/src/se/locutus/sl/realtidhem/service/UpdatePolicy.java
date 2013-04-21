package se.locutus.sl.realtidhem.service;

import java.util.HashMap;
import java.util.List;

import se.locutus.sl.realtidhem.R;
import se.locutus.sl.realtidhem.config.HomeWidgetConfiguration;
import se.locutus.sl.realtidhem.config.WidgetConfiguration;

import android.app.ActivityManager;
import android.app.ActivityManager.RunningTaskInfo;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.os.PowerManager;

public class UpdatePolicy extends BroadcastReceiver {

  public static enum UpdatePolicyResults {
    GO_AHEAD(false, false),
    ACTIVIY_ERROR(false, false),
    SCREEN_OFF(false, true),
    BATTERY_LOW(false, true),
    NO_NETWORK_INFO(true, true),
    LOCATION_TOO_FAR(false, false),
    LOCATION_ERROR(true, true);

    public boolean error;
    public boolean finalStale;
    private UpdatePolicyResults(boolean error, boolean finalStale) {
      this.error = error;
      this.finalStale = finalStale;
    }
  }

  private String launcherPkg;
  private final UpdateService service;
  private final ActivityManager am;

  private boolean screenOn = true;
  private boolean batteryOk = true;
  private boolean launcherActivity = true;
  private boolean networkActive = true;

  private HashMap<UpdatePolicyResults, CharSequence[]> messages = 
      new HashMap<UpdatePolicyResults, CharSequence[]>();

  public UpdatePolicy(UpdateService service, String launcherPkg,
      int unlockUpdateDelay, int backgroundUpdateCheck) {
    am = (ActivityManager)service.getSystemService(Context.ACTIVITY_SERVICE);
    this.service = service;
    if (launcherPkg == null || launcherPkg.startsWith("se.locutus.sl.realtidhem")) {
      this.launcherPkg = findLauncher();
    } else {
      this.launcherPkg = launcherPkg;
    }

    PowerManager pm = (PowerManager) service.getSystemService(Context.POWER_SERVICE);
    screenOn = pm.isScreenOn();

    messages.put(UpdatePolicyResults.BATTERY_LOW, new CharSequence[] {
        service.getResources().getText(R.string.batteryLow),
        service.getResources().getText(R.string.clickToUpdate)
    });
    messages.put(UpdatePolicyResults.NO_NETWORK_INFO, new CharSequence[] {
        service.getResources().getText(R.string.netError),
        service.getResources().getText(R.string.netErrorHelper)
    });
    messages.put(UpdatePolicyResults.SCREEN_OFF, new CharSequence[] {
        service.getResources().getString(R.string.updateVerySoon, unlockUpdateDelay/1000),
        service.getResources().getText(R.string.clickToUpdate)
    });
    messages.put(UpdatePolicyResults.ACTIVIY_ERROR, new CharSequence[] {
        service.getResources().getString(R.string.updateVerySoon, backgroundUpdateCheck/1000),
        service.getResources().getText(R.string.clickToUpdate)
    });
    messages.put(UpdatePolicyResults.LOCATION_ERROR, new CharSequence[] {
        service.getResources().getText(R.string.locationError),
        service.getResources().getText(R.string.locationErrorHelper)
    });
    messages.put(UpdatePolicyResults.LOCATION_TOO_FAR, new CharSequence[] {
        service.getResources().getText(R.string.tooFar1),
        service.getResources().getText(R.string.tooFar2)
    });
  }

  private boolean launcherIsActive() {
    if (launcherPkg == null) {
      return true;
    }
    List<RunningTaskInfo> runningTasks = am.getRunningTasks(1);

    if (runningTasks.size() > 0 &&
        runningTasks.get(0).baseActivity.getPackageName()
            .startsWith(launcherPkg)) {
      return true;
    } else {
      return false;
    }
  }

  private UpdatePolicyResults proceedAfterLocationChecks(WidgetConfiguration config) {
    if (config.isFurtherThan(service.getMinDistance())) {
      return UpdatePolicyResults.LOCATION_TOO_FAR;
    }
    if (config.locationIsStale() && config instanceof HomeWidgetConfiguration) {
      return UpdatePolicyResults.LOCATION_ERROR;
    }
    return UpdatePolicyResults.GO_AHEAD;
  }

  public String getAndSetLauncher() {
    launcherPkg = findLauncher();
    return launcherPkg;
  }

  private String findLauncher() {
    ActivityManager am =
        (ActivityManager)service.getSystemService(Context.ACTIVITY_SERVICE);

    List<RunningTaskInfo> runningTasks = am.getRunningTasks(2);
    for (RunningTaskInfo t : runningTasks) {
      if (t != null && t.numRunning > 0) {
        ComponentName cn = t.baseActivity;
        if (cn == null) continue;
        String pkg = cn.getPackageName();

        if (!pkg.startsWith("se.locutus.sl.realtidhem"))
          return pkg;
      }
    }
    return null;
  }

  private NetworkInfo determineActiveNetworkInfo(
      NetworkInfo[] networkinfo) {

    if (networkinfo == null) return null;

    NetworkInfo connected = null;
    NetworkInfo connecting = null;

    for( int i = 0; i< networkinfo.length; i++) {
      if( networkinfo[i].isConnected()) {
        connected = networkinfo[i];
      } else  if(networkinfo[i].isConnectedOrConnecting()) {
        connecting = networkinfo[i];
      }
    }
    return connected != null ? connected : connecting;
  }

  public String getLauncherPkg() {
    return launcherPkg;
  }

  public void prepareUpdate() {
    launcherActivity =  launcherIsActive();
    ConnectivityManager con = (ConnectivityManager)service.getSystemService(
        Context.CONNECTIVITY_SERVICE);
    NetworkInfo activeNetworkInfo = determineActiveNetworkInfo(con.getAllNetworkInfo());
    networkActive = activeNetworkInfo != null;
  }

  public UpdatePolicyResults shouldUpdateNow(WidgetConfiguration config) {
    if (!screenOn) {
      return UpdatePolicyResults.SCREEN_OFF;
    }
    if (!batteryOk) {
      return UpdatePolicyResults.BATTERY_LOW;
    }
    if (!launcherActivity) {
      return UpdatePolicyResults.ACTIVIY_ERROR;
    }
    if (!networkActive) {
      return UpdatePolicyResults.NO_NETWORK_INFO;
    }
    return config == null ? UpdatePolicyResults.GO_AHEAD : proceedAfterLocationChecks(config);
  }

  public CharSequence[] getMessagesForResult(UpdatePolicyResults result) {
    return messages.get(result);
  }

  @Override
  public void onReceive(Context context, Intent intent) {
    String action = intent.getAction();
    if (action.equals(Intent.ACTION_SCREEN_OFF)) {
      this.screenOn = false;
      service.disableTimer("Screen off");
    } else if (action.equals(Intent.ACTION_SCREEN_ON)) {
      this.screenOn = true;
      if (service.allWidgetsAreStale()) {
        if (service.useAutomaticUpdate()) {
          CharSequence[] staleMessages = messages.get(UpdatePolicyResults.SCREEN_OFF);
          service.initTimer(service.WAKE_START_DELAY, service.isBackgroundMode() ?
              service.BACKGROUND_REFRESH_DELAY : UpdateService.STANDARD_REFRESH_DELAY);
          service.setStaleMessages(staleMessages[0], staleMessages[1], false);
        } else {
          service.setStaleMessages(context.getResources().getText(R.string.manually), 
              context.getResources().getText(R.string.clickToUpdate), true);
        }
      }
    } else if (action.equals(Intent.ACTION_BATTERY_LOW)) {
      this.batteryOk = false;
    } else if (action.equals(Intent.ACTION_BATTERY_OKAY)) {
      this.batteryOk = true;
    }
  }
}
