package se.locutus.sl.realtidhem;



import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;
import android.content.Intent;
import android.util.Log;




public class SLRealtidWidgetSmall extends AppWidgetProvider {


	
	@Override
	public void onEnabled(Context context) {
		Log.w("SL widget", "UPDATE UPDATE UPDATE");
		
	}




	public void onUpdate(Context context, AppWidgetManager appWidgetManager,
	        int[] widgetIds) {   


			 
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