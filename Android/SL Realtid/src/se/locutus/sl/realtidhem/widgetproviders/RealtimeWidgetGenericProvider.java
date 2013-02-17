package se.locutus.sl.realtidhem.widgetproviders;

import se.locutus.sl.realtidhem.R;
import se.locutus.sl.realtidhem.config.ConfigurationManager;
import se.locutus.sl.realtidhem.config.WidgetConfiguration;
import se.locutus.sl.realtidhem.service.UpdateService;
import se.locutus.sl.realtidhem.service.UpdateServiceBroadcastReceiver;
import se.locutus.sl.realtidhem.util.BallGraphics;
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

  protected static PendingIntent createPendingIntentAction(Context c, String action, int widgetId) {
    Intent active = new Intent(c, UpdateService.class);
    active.setAction(action);
    active.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId);
    return PendingIntent.getService(c, widgetId, active, PendingIntent.FLAG_UPDATE_CURRENT);
  }

  public static void setAllWidgetViews(Context context, RemoteViews views,
      WidgetConfiguration config, PendingIntent mainTouchIntent) {

    int  widgetId = config.getID();
    if (mainTouchIntent == null) {
      // Always set the pending main touch intent.
      mainTouchIntent = 
          createPendingIntentAction(context, 
              UpdateServiceBroadcastReceiver.ACTION_WIDGET_TOUCH, widgetId);
      views.setOnClickPendingIntent(R.id.widgetmain, mainTouchIntent);
    }

    if (config.isBall()) {
      config.views.setImageViewBitmap(R.id.widgetmain,
          BallGraphics.getStaleGraphics(config.getName(), config.getTextColor()));
    } else {
      views.setTextViewText(R.id.widgettext, config.line2);
      views.setTextViewText(R.id.widgetline1, config.line1);
      views.setTextViewText(R.id.widgetmin, config.minLine);
      views.setTextViewText(R.id.widgettag, config.getName());

      if (config.hasMultipleLocations()) {
        if (config.isRightSelect()) {
          views.setImageViewResource(R.id.rarrow, R.drawable.rarrow);
          PendingIntent pendingIntent = createPendingIntentAction(context,
              UpdateServiceBroadcastReceiver.ACTION_WIDGET_TOUCH_RIGHT, widgetId);
          views.setOnClickPendingIntent(R.id.rarrow, pendingIntent);
        } else {
          views.setImageViewResource(R.id.rarrow, R.drawable.adummy);        
        }
        if (config.isLeftSelect()) {
          views.setImageViewResource(R.id.larrow, R.drawable.larrow);
          PendingIntent pendingIntent = createPendingIntentAction(context,
              UpdateServiceBroadcastReceiver.ACTION_WIDGET_TOUCH_LEFT, widgetId);
          views.setOnClickPendingIntent(R.id.larrow, pendingIntent);
        } else {
          views.setImageViewResource(R.id.larrow, R.drawable.adummy);
        }
      } else {
        views.setImageViewResource(R.id.rarrow, R.drawable.adummy);
        views.setImageViewResource(R.id.larrow, R.drawable.adummy);
      }
    
      PendingIntent pendingIntent = createPendingIntentAction(context,
          UpdateServiceBroadcastReceiver.ACTION_WIDGET_TOUCH_MIDDLE, widgetId);
      views.setOnClickPendingIntent(R.id.widgettext, pendingIntent);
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
      WidgetConfiguration config = service == null ? 
          null : service.getWidgetConfiguration(widgetId);
      RemoteViews views = config == null ? 
          new RemoteViews(context.getPackageName(), R.layout.widgetlayout_t1) :
              config.getRemoteViews();

      // Always set the pending main touch intent.
      PendingIntent actionPendingIntent = 
          createPendingIntentAction(context, 
              UpdateServiceBroadcastReceiver.ACTION_WIDGET_TOUCH, widgetId);
      views.setOnClickPendingIntent(R.id.widgetmain, actionPendingIntent);

      // Set other properties if configuration is available.
      if (config != null) {
        setAllWidgetViews(context, views, config, actionPendingIntent);
      }

      appWidgetManager.updateAppWidget(widgetId, views);
    }
  }

  @Override
  public void onDeleted(Context context, int[] appWidgetIds) {
    super.onDeleted(context, appWidgetIds);
    ConfigurationManager.deleteWidget(appWidgetIds, context);
  }
}
