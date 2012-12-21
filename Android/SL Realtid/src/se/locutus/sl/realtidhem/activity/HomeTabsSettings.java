package se.locutus.sl.realtidhem.activity;

import java.util.Locale;

import se.locutus.sl.realtidhem.R;
import se.locutus.sl.realtidhem.service.UpdateService;

import android.app.Activity;
import android.app.TabActivity;
import android.appwidget.AppWidgetManager;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.Resources;
import android.os.Bundle;
import android.preference.PreferenceManager;
import android.widget.TabHost;



public class HomeTabsSettings extends TabActivity {

	private int mAppWidgetId;	
	private Intent stopIntent;
	
	private void addExtras(Intent i) {
		i.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,  mAppWidgetId);
	}

	@Override
	protected void onResume() {
		// TODO Auto-generated method stub
		super.onResume();
		
	}

	public static SharedPreferences settings;
	
	@Override
	protected void onCreate(Bundle savedInstanceState) {
		// TODO Auto-generated method stub
		 super.onCreate(savedInstanceState);
		 
		 setContentView(R.layout.tabsettings);
		 
			settings = PreferenceManager.getDefaultSharedPreferences(this);   
			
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
		  }
		 

		    Resources res = getResources(); // Resource object to get Drawables
		    TabHost tabHost = this.getTabHost();  // The activity TabHost
		    TabHost.TabSpec spec;  // Resusable TabSpec for each tab
		    Intent intent;  // Reusable Intent for each tab

		    // Create an Intent to launch an Activity for the tab (to be reused)
		    stopIntent = new Intent().setClass(this, HomeStopConfiguration.class);
		    addExtras(stopIntent);
		    
		    spec = tabHost.newTabSpec("stops").setIndicator(this.getResources().getString(R.string.home),res.getDrawable(R.drawable.homec)).setContent(stopIntent);
		    tabHost.addTab(spec);
		 
		    
		    // Do the same for the other tabs
		    intent = new Intent().setClass(this, HomeWidgetSettings.class);
		    addExtras(intent);
		    spec = tabHost.newTabSpec("settings").setIndicator(this.getResources().getString(R.string.homeparameters),
		                      res.getDrawable(R.drawable.homeset))
		                  .setContent(intent);
		    tabHost.addTab(spec);

		  
		    tabHost.setCurrentTab(0);
		   
	}
	
	


	@Override
	protected void onNewIntent(Intent intent) {
		// TODO Auto-generated method stub
		super.onNewIntent(intent);
		this.setIntent(intent);
	}

	@Override
	protected void onDestroy() {
		super.onDestroy();
	

		if( settings.contains("configurationOK"+this.mAppWidgetId)) {
			Intent resultValue = new Intent();
			resultValue.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, mAppWidgetId);
			this.setResult(RESULT_OK, resultValue);			
		} else {
			this.setResult(RESULT_CANCELED);
		}
		
		if( this.isFinishing() ) {	
			Intent i = new Intent(this, UpdateService.class);
			this.stopService(i);
			Intent is = new Intent(this, UpdateService.class);
			//is.putExtra("updateLauncher", true);
			this.startService(is);
			
		}
	}

	@Override
	  public void finishFromChild(Activity child) {
		if( settings.contains("sid"+this.mAppWidgetId)) {
			Intent resultValue = new Intent();
			resultValue.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, mAppWidgetId);
			SharedPreferences.Editor edit = settings.edit();
			edit.putBoolean("configurationOK"+this.mAppWidgetId,true);
			edit.commit();
			
			this.setResult(RESULT_OK, resultValue);		
			
		} else {
			this.setResult(RESULT_CANCELED);
		}
		this.finish();
	  }	
}
