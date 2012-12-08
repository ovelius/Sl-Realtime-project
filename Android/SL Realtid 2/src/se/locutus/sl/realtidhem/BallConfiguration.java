package se.locutus.sl.realtidhem;

import android.app.Activity;
import android.appwidget.AppWidgetManager;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;

public class BallConfiguration extends Activity {

	@Override
	protected void onActivityResult(int requestCode, int resultCode, Intent data) {
		// TODO Auto-generated method stub
		super.onActivityResult(requestCode, resultCode, data);
		if( resultCode == RESULT_OK) {
			
		  	Intent resultValue = new Intent();
		   	resultValue.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, mAppWidgetId);   
			this.setResult(RESULT_OK,resultValue);
		}
		this.finish();
		Log.w("Ballhost", "ActivityResult:"+resultCode);
	}

	public final static int ICE_CREAM_SANDWICH = 14;
	public final static int ICE_CREAM_SANDWICH_MR1= 15;
	
	
	
	private int mAppWidgetId;
	@Override
	protected void onCreate(Bundle savedInstanceState) {
		// TODO Auto-generated method stub
		super.onCreate(savedInstanceState);
		

		Intent i = getIntent();
		Bundle extras = i.getExtras();
		mAppWidgetId =AppWidgetManager.INVALID_APPWIDGET_ID;
		if (extras != null) {
	            mAppWidgetId = extras.getInt( AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID);	             
		}
		Intent c = new Intent(this, TabSettingsHost.class);
		c.putExtra("widgetSize", WidgetConfiguration.WIDGET_SIZE_BALL);
		c.putExtra( AppWidgetManager.EXTRA_APPWIDGET_ID, mAppWidgetId );
		startActivityForResult(c, 0);
	}
	
	





}