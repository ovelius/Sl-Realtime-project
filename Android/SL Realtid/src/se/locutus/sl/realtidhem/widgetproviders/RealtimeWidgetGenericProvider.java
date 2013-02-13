package se.locutus.sl.realtidhem.widgetproviders;

import se.locutus.sl.realtidhem.R;
import se.locutus.sl.realtidhem.config.WidgetConfiguration;
import se.locutus.sl.realtidhem.service.UpdateService;
import se.locutus.sl.realtidhem.service.UpdateServiceBroadcastReceiver;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;
import android.content.Intent;
import android.widget.RemoteViews;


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
    UpdateService service = UpdateService.getInstance();
    if (service == null) {
      Intent in = new Intent(context, UpdateService.class);   
      context.startService(in); 
    } 

    for (int widgetId : widgetIds) {
      WidgetConfiguration config = service == null ? null : 
                                                     service.getWidgetConfiguration(widgetId);
      RemoteViews views = config == null ? 
          new RemoteViews(context.getPackageName(), R.layout.widgetlayout_t1) :
              config.getRemoteViews(false);

      // Always set the pending intent.
      PendingIntent actionPendingIntent = 
          UpdateService.createPendingIntentAction(context, 
              UpdateServiceBroadcastReceiver.ACTION_WIDGET_TOUCH, widgetId);
      views.setOnClickPendingIntent(R.id.widgetmain, actionPendingIntent);

      if (config != null) {
        views.setTextViewText(R.id.widgettext, config.line2);
        views.setTextViewText(R.id.widgetline1, config.line1);
        views.setTextViewText(R.id.widgetmin, config.minLine);
        views.setTextViewText(R.id.widgettag, config.getName());
      }
      appWidgetManager.updateAppWidget(widgetId, views);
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
