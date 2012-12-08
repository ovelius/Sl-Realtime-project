package se.locutus.sl.realtidhem;


import java.util.Locale;
import android.app.TabActivity;
import android.appwidget.AppWidgetManager;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.Resources;
import android.os.Bundle;
import android.preference.PreferenceManager;
import android.util.Log;
import android.widget.TabHost;
import android.widget.Toast;

public class TabSettingsHost extends TabActivity {
	
	private int mAppWidgetId;	
	private int widgetSize;
	private int type = -1;
	private SharedPreferences settings;

	private void addExtras(Intent i) {
		i.putExtra("type", type);
		i.putExtra("widgetSize", widgetSize);
		i.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,  mAppWidgetId);
	}
	
	
	@Override
	protected void onCreate(Bundle savedInstanceState) {
		// TODO Auto-generated method stub
		 super.onCreate(savedInstanceState);
		 
		 setContentView(R.layout.tabsettings);
		 Log.w("sl", "Creating tabactivity");
		 
			settings = PreferenceManager.getDefaultSharedPreferences(getBaseContext());
			
			if(settings.contains("locale")) {
				Locale locale = new Locale(settings.getString("locale", "sv"));
				Locale.setDefault(locale);
				android.content.res.Configuration config = new android.content.res.Configuration();
				config.locale = locale;
				getBaseContext().getResources().updateConfiguration(config,
				      getBaseContext().getResources().getDisplayMetrics());
			}
		 
		  Intent i = getIntent();		  
		  Bundle extras = i.getExtras();
		  mAppWidgetId =AppWidgetManager.INVALID_APPWIDGET_ID;
		  if (extras != null) {
		            mAppWidgetId = extras.getInt( AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID);
		            if( config != null && config.getID() !=mAppWidgetId  )
		            	config = null;
		            type = extras.getInt("type",-1);
		            widgetSize = extras.getInt("widgetSize");    
		  }
		 

		    Resources res = getResources(); // Resource object to get Drawables
		    TabHost tabHost = this.getTabHost();  // The activity TabHost
		    TabHost.TabSpec spec;  // Resusable TabSpec for each tab
		    Intent intent;  // Reusable Intent for each tab

		    // Create an Intent to launch an Activity for the tab (to be reused)
		    intent = new Intent().setClass(this,  ListStops.class);
		    addExtras(intent);
		    
		    spec = tabHost.newTabSpec("stops").setIndicator(this.getResources().getString(R.string.stops),res.getDrawable(R.drawable.stops)).setContent(intent);
		    tabHost.addTab(spec);

		    if( this.widgetSize != WidgetConfiguration.WIDGET_SIZE_BALL) {
		    	intent = new Intent().setClass(this, WidgetSettings.class);
		    	addExtras(intent);
		    	spec = tabHost.newTabSpec("wsettings").setIndicator(this.getResources().getString(R.string.widgetsettings),
		                      res.getDrawable(R.drawable.settings))
		                  .setContent(intent);
		    	tabHost.addTab(spec);
		    }
		    
		    
		    // Do the same for the other tabs
		    intent = new Intent().setClass(this, GlobalSettings.class);
		    addExtras(intent);
		    spec = tabHost.newTabSpec("settings").setIndicator(this.getResources().getString(R.string.commonsettings),
		                      res.getDrawable(android.R.drawable.ic_menu_manage))
		                  .setContent(intent);
		    tabHost.addTab(spec);

		  
		    tabHost.setCurrentTab(0);
		    
		 
		   
	}
	
	
	
	


	@Override
	protected void onPause() {
		// TODO Auto-generated method stub
		super.onPause();
		if( config == null) {
			this.setResult(RESULT_CANCELED);
		//	Log.w("Tabhost", "Pause, invalid result");
		} else {
			Intent resultValue = new Intent();
			resultValue.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, mAppWidgetId);
			this.setResult(RESULT_OK,resultValue);
			//Log.w("Tabhost", "Pause, valid result");
		}
		
	}

	
	
	


	@Override
	protected void onNewIntent(Intent intent) {
		// TODO Auto-generated method stub
		super.onNewIntent(intent);
		this.setIntent(intent);
		Log.e("sl", "New intent!");
		this.onCreate(new Bundle());
	}


	@Override
	protected void onResume() {
		super.onResume();
		if( config != null && !config.hasMultipleLocations()){
			Toast.makeText(this, this.getResources().getString(R.string.pressBack), Toast.LENGTH_SHORT).show();
		}
	}

	@Override
	protected void onDestroy() {
		super.onDestroy();
		
		if( this.isFinishing() &&  config != null) {
			Intent i = new Intent(this, UpdateService.class);
			this.stopService(i);
			Intent is = new Intent(this, UpdateService.class);
			//is.putExtra("updateLauncher", true);
			this.startService(is);
			config = null;
		}
	}

	private static WidgetConfiguration config;	
	public static boolean hasConfig() {
		return config != null;
	}
	public static void setConfig(WidgetConfiguration config) {
		 TabSettingsHost.config = config;
	}
	public static WidgetConfiguration getConfig() {
		return config;
	}
}
