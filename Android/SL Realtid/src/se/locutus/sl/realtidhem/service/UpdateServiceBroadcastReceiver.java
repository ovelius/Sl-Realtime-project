package se.locutus.sl.realtidhem.service;


import se.locutus.sl.realtidhem.R;

import android.appwidget.AppWidgetManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.net.ConnectivityManager;
import android.util.Log;

public class UpdateServiceBroadcastReceiver extends BroadcastReceiver {
  public static final String ACTION_WIDGET_TOUCH = "se.locutus.sl.realtid.TouchSlWidget";
  public static final String ACTION_WIDGET_TOUCH_LEFT = "se.locutus.sl.realtid.TouchLeftSlWidget";
  public static final String ACTION_WIDGET_TOUCH_RIGHT = "se.locutus.sl.realtid.TouchRightSlWidget";
  public static final String ACTION_WIDGET_TOUCH_MIDDLE = "se.locutus.sl.realtid.TouchMiddleSlWidget";

  private static UpdateService service;

  public UpdateServiceBroadcastReceiver(UpdateService service) {
    UpdateServiceBroadcastReceiver.service = service;
  }

  @Override
  public void onReceive(Context context, Intent intent) {
    String action = intent.getAction();

    if (action.equals(Intent.ACTION_SCREEN_OFF)) {
      UpdateService.setScreenOn(false);
      service.disableTimer();
    } else if (action.equals(Intent.ACTION_SCREEN_ON)) {
      if (service.isAutomatic()) {
        UpdateService.setScreenOn(true);
        service.initTimer(context, UpdateService.WAKE_START_DELAY, UpdateService.STANDARD_REFRESH_DELAY);
        if (service.isStale())
          service.setStaleMessages( (String)context.getResources().getText(R.string.updateVerySoon), (String)context.getResources().getText(R.string.clickToUpdate),false);
        } else if(service.headsetOn()) {
          // TODO
        }
        } else if (action.equals(Intent.ACTION_BATTERY_LOW)) {
          service.setBatteryOK(false);
        } else if (action.equals(Intent.ACTION_BATTERY_OKAY)) {
          service.setBatteryOK(true);
          service.disableTimer();
          service.initTimer(service);
        } else if(action.equals(ConnectivityManager.ACTION_BACKGROUND_DATA_SETTING_CHANGED)) {
          Log.w(UpdateService.LOGTAG, "Background data settings changed");
          ConnectivityManager con = (ConnectivityManager)context.getSystemService(Context.CONNECTIVITY_SERVICE);
          boolean backgroundDataEnabled = con.getBackgroundDataSetting();
        if(backgroundDataEnabled)   {
          service.disableTimer();
          service.initTimer(context);
        }
      } else if(action.equals(Intent.ACTION_CONFIGURATION_CHANGED)) {  
        service.resetText(AppWidgetManager.getInstance(context));
      } else if(action.equals(Intent.ACTION_HEADSET_PLUG)){
        Log.e("sl widget", "Extra headset value:"+intent.getExtras().getInt("state"));
        service.setHeadSetStatus( intent.getExtras().getInt("state") != 0  );
      }
  }

  public static void widgetProviderOnReceive(Context context, Intent intent) {
    String action = intent.getAction();
    if (action.equals(UpdateServiceBroadcastReceiver.ACTION_WIDGET_TOUCH)) { 
      if( intent.getExtras() != null) {
        int index = intent.getExtras().getInt(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID);
        UpdateService.touchWidget(index, context);
      }
    }
    if (service == null) return;

    if (action.equals(UpdateServiceBroadcastReceiver.ACTION_WIDGET_TOUCH_LEFT)) {
      int index = intent.getExtras().getInt(AppWidgetManager.EXTRA_APPWIDGET_ID,
          AppWidgetManager.INVALID_APPWIDGET_ID);
      service.changeStopIndex( index, -1);
    } else if (action.equals(UpdateServiceBroadcastReceiver.ACTION_WIDGET_TOUCH_RIGHT)) {
      int index = intent.getExtras().getInt(
          AppWidgetManager.EXTRA_APPWIDGET_ID,
          AppWidgetManager.INVALID_APPWIDGET_ID);
      service.changeStopIndex( index, 1);
    } else if (action.equals(UpdateServiceBroadcastReceiver.ACTION_WIDGET_TOUCH_MIDDLE)) {
      int index = intent.getExtras().getInt(
          AppWidgetManager.EXTRA_APPWIDGET_ID,
          AppWidgetManager.INVALID_APPWIDGET_ID);
      service.linkClick( index); 
    }
  }
}
