package se.locutus.sl.realtidhem.widgetproviders;

import se.locutus.sl.realtidhem.R;
import se.locutus.sl.realtidhem.config.WidgetConfiguration;
import se.locutus.sl.realtidhem.service.UpdateService;
import se.locutus.sl.realtidhem.service.UpdateServiceBroadcastReceiver;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.content.Context;
import android.content.Intent;
import android.widget.RemoteViews;

public class SLRealtidWidgetBall extends RealtimeWidgetGenericProvider {

  @Override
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
          new RemoteViews(context.getPackageName(), R.layout.ball_layout) :
              config.getRemoteViews(false);

      // Always set the pending intent.
      PendingIntent actionPendingIntent = 
          UpdateService.createPendingIntentAction(context, 
              UpdateServiceBroadcastReceiver.ACTION_WIDGET_TOUCH, widgetId);
      views.setOnClickPendingIntent(R.id.widgetmain, actionPendingIntent);

      appWidgetManager.updateAppWidget(widgetId, views);
    }
  }

}