package se.locutus.sl.realtidhem.widgetproviders;

import se.locutus.sl.realtidhem.config.WidgetConfiguration;
import se.locutus.sl.realtidhem.service.UpdateService;
import se.locutus.sl.realtidhem.service.UpdateServiceBroadcastReceiver;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;
import android.content.Intent;


public class RealtimeWidgetGenericProvider extends AppWidgetProvider {
  @Override
  public void onEnabled(Context context) {
    super.onEnabled(context);
    if(!UpdateService.hasInstance()) {
      Intent in = new Intent(context, UpdateService.class);   
      context.startService(in); 
    }
  }

  public void onUpdate(Context context, AppWidgetManager appWidgetManager,
                       int[] widgetIds) {
    super.onUpdate(context, appWidgetManager, widgetIds);
    if(!UpdateService.hasInstance()) {
      Intent in = new Intent(context, UpdateService.class);   
      context.startService(in); 
    } else {
      UpdateService.update(appWidgetManager);
    }
  }

  @Override
  public void onReceive(Context context, Intent intent) {
    super.onReceive(context, intent);
    UpdateServiceBroadcastReceiver.widgetProviderOnReceive(context, intent);
  }

  @Override
  public void onDeleted(Context context, int[] appWidgetIds) {
    super.onDeleted(context, appWidgetIds);
    WidgetConfiguration.deleteWidget(appWidgetIds, context);
  }  
}
