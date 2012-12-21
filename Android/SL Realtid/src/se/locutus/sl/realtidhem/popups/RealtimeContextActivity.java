package se.locutus.sl.realtidhem.popups;

import java.util.HashMap;

import se.locutus.sl.realtidhem.DeviationMessageFilter;
import se.locutus.sl.realtidhem.R;
import se.locutus.sl.realtidhem.activity.TabSettingsHost;
import se.locutus.sl.realtidhem.config.WidgetConfiguration;
import se.locutus.sl.realtidhem.service.UpdateService;
import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.Dialog;
import android.appwidget.AppWidgetManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.preference.PreferenceManager;
import android.view.View;
import android.view.View.OnClickListener;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.TextView;


public class RealtimeContextActivity extends Activity {

	private long resumeTime;
	private UpdateService service;
	
	@Override
  protected void onCreate(Bundle savedInstanceState) {
    super.onCreate(savedInstanceState);
    this.setContentView(R.layout.realtimedialog);
		View v = (View)this.findViewById(R.id.closetome);
		service = UpdateService.getInstance(this);
		if (service == null) { this.finish(); return; }
		if(service.hasLocation()) {
		  v.setVisibility(View.VISIBLE);
		} else {
			v.setVisibility(View.GONE);
		}
		
		if( service.getOpenURL() != null) {
			String url = service.getOpenURL();
			v = findViewById(R.id.urlbar);
			v.setVisibility(View.VISIBLE);
			String text = this.getString(R.string.urlopen)+"("+url+")";
			((TextView)findViewById(R.id.urlText)).setText(text);
		}
		
		if(DeviationMessageFilter.hasDeviations(config.getID(), config.getLocationIndex())) {
			v = findViewById(R.id.deviationsRow);
			v.setVisibility(View.VISIBLE);
		}
		
		if( service != null) {
			String msg = service.getIdleTextMessage();
			if( msg != null)
				this.setTitle(msg);			
		}
		if(config.isTempLocked()) {
			TextView tv = (TextView)findViewById(R.id.tempText);
			tv.setText(R.string.temporaryUnlock);
		}
		
	}

	private boolean isTime() {
		return System.currentTimeMillis() > (this.resumeTime + 700);
	}
	
	public void openURL(View target) {
		if (this.isTime()) {
			Intent browserIntent = new Intent("android.intent.action.VIEW", Uri.parse(service.getOpenURL()));
			browserIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
			startActivity(browserIntent);
		}
	}
	
	public void showDeviations(View target) {
		if (this.isTime()) {
			DeviationMessageFilter.showDeviations(this, config.getID(), config.getLocationIndex());
		}
	}
	
	
	public void closeToMeClick(View target) {		
		if( this.isTime()) {
			if(!config.isTempLocked()) {
				Intent i = new Intent().setClass(this, CloseConfig.class);
				i.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, config.getID());
				this.startActivity(i);
				this.finish();
			} else {
				SharedPreferences settings =PreferenceManager.getDefaultSharedPreferences(getBaseContext());
				config.unlockTemp(settings);
				this.finish();
			}
		}
	}
	
	public void showSettings(View target) {
		if (this.isTime()) {
			Intent i = new Intent().setClass(this, TabSettingsHost.class);
			i.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, config.getID());
			i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK );
			i.setAction(this.getClass().getPackage().toString()+this.getClass().toString());
			TabSettingsHost.setConfig(config);			
			i.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,  config.getID());
			this.startActivity(i);
		}
	}
	
  public void reportProblem(View target) {
    if( this.isTime()) {
      int index = config.getLocationIndex();
			Intent i = new Intent(Intent.ACTION_SEND);  
      i.setType("message/rfc822");
      i.putExtra(Intent.EXTRA_EMAIL, new String[]{"erik.ovelius@gmail.com"});  
      i.putExtra(Intent.EXTRA_SUBJECT,"SL Realtid: Feedback för hållplats "+config.getLocationName(index)+" ("+config.getLocationSite(index)+")");  

      StringBuilder b = new StringBuilder("Felsökningsinfo: ");
      HashMap<String,String> data = new HashMap<String,String>();
      config.sendMessage(data, config.getID(), index);

			for(String k : data.keySet()) {
				b.append(k);
				b.append(":"); 
				b.append(data.get(k).toString());
				b.append("\n");
			}
      b.append("\nBeskriv ditt problem:\n\n");
      i.putExtra(Intent.EXTRA_TEXT,b.toString());  
      startActivity(Intent.createChooser(i, ""));      
		}
	}
	
  @SuppressLint("CommitPrefEdits")
  public static void donateWindow(final SharedPreferences settings,
      final Context ctx ) {
    final SharedPreferences.Editor edit = settings.edit();
    if (settings.getBoolean("showDonateHelper", true)) {
      final Dialog dialog = new Dialog(ctx);
	    dialog.setContentView(R.layout.donateintro);
	    dialog.setTitle(R.string.donateTitle);
	    dialog.setCancelable(true);

	    Button button = (Button) dialog.findViewById(R.id.Button01);
      button.setOnClickListener(new OnClickListener() {
      @Override
      public void onClick(View v) {
        CheckBox b = (CheckBox)dialog.findViewById(R.id.notagain);
        if(b.isChecked()) {
          edit.putBoolean("showDonateHelper", false);
          edit.commit();
        }
        Intent sendIntent = new Intent(Intent.ACTION_VIEW);         
        sendIntent.setData(Uri.parse("sms:72550"));
        sendIntent.putExtra("sms_body","realtidsms <din text här>");
        sendIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        ctx.startActivity(sendIntent);
      	dialog.cancel();
        }
      });
      dialog.show();
		} else {
      Intent sendIntent = new Intent(Intent.ACTION_VIEW);         
			sendIntent.setData(Uri.parse("sms:72550"));
			sendIntent.putExtra("sms_body","realtidsms ");
			sendIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
			ctx.startActivity(sendIntent);
		}
	}
	
	public void sendDonation(View target) {
		if( this.isTime()) {			
			SharedPreferences settings =PreferenceManager.getDefaultSharedPreferences(getBaseContext());
			donateWindow(settings, this);			
		}
	}
	
	public void showOnMap(View target) {
		if( this.isTime()	) {
			int index = config.getLocationIndex();
			double lat = config.getLocationLat(index);
	    	double lng = config.getLocationLng(index);
	    	String name = android.net.Uri.encode(config.getLocationName(index));
	    	String url = "http://maps.google.com/maps?q="+lat+","+lng+"%20("+name+")";	        
	    	Intent map = new Intent("android.intent.action.VIEW", Uri.parse(url));
			map.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
			startActivity(map);
		}
	}
	
	@Override
	protected void onResume() {
		super.onResume();
		this.resumeTime = System.currentTimeMillis();
	}

	private static WidgetConfiguration config;
	
	public static void setConfig(WidgetConfiguration c) {
		config = c;
	}
	
	public static WidgetConfiguration getConfig() {
		return config;
	}
	
}
