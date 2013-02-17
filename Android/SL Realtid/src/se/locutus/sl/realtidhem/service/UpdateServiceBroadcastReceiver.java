package se.locutus.sl.realtidhem.service;


import se.locutus.sl.realtidhem.R;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class UpdateServiceBroadcastReceiver extends BroadcastReceiver {
  public static final String ACTION_UPDATE_WIDGET = "se.locutus.sl.realtid.UpdateWidget";
  public static final String ACTION_WIDGET_TOUCH = "se.locutus.sl.realtid.TouchSlWidget";
  public static final String ACTION_WIDGET_TOUCH_LEFT = "se.locutus.sl.realtid.TouchLeftSlWidget";
  public static final String ACTION_WIDGET_TOUCH_RIGHT = "se.locutus.sl.realtid.TouchRightSlWidget";
  public static final String ACTION_WIDGET_TOUCH_MIDDLE = "se.locutus.sl.realtid.TouchMiddleSlWidget";
  public static final String ALL_INTENTS[] = {ACTION_WIDGET_TOUCH, ACTION_WIDGET_TOUCH_LEFT,
      ACTION_WIDGET_TOUCH_RIGHT, ACTION_WIDGET_TOUCH_MIDDLE};

  private UpdateService service;

  public UpdateServiceBroadcastReceiver(UpdateService service) {
    this.service = service;
  }

  @Override
  public void onReceive(Context context, Intent intent) {
    String action = intent.getAction();
    if (action.equals(Intent.ACTION_SCREEN_OFF)) {
      service.setScreenOn(false);
      service.disableTimer();
    } else if (action.equals(Intent.ACTION_SCREEN_ON) && service.isAutomatic()) {
      service.setScreenOn(true);
      service.initTimer(context, UpdateService.WAKE_START_DELAY, UpdateService.STANDARD_REFRESH_DELAY);
      if (service.isStale()) {
        service.setStaleMessages((String)context.getResources().getText(R.string.updateVerySoon), 
            (String)context.getResources().getText(R.string.clickToUpdate),false);
      }
    } else if (action.equals(Intent.ACTION_BATTERY_LOW)) {
      service.setBatteryOK(false);
    } else if (action.equals(Intent.ACTION_BATTERY_OKAY)) {
      service.setBatteryOK(true);
      service.disableTimer();
      service.initTimer(service); 
    }
  }
}
