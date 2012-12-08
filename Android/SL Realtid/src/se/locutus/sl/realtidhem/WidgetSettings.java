package se.locutus.sl.realtidhem;

import android.app.Activity;
import android.app.Dialog;
import android.appwidget.AppWidgetManager;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.preference.PreferenceManager;
import android.speech.tts.TextToSpeech;
import android.view.View;
import android.widget.CheckBox;
import android.widget.ImageView;
import android.widget.TextView;

public class WidgetSettings extends Activity {


	private CheckBox autoselect;
	private CheckBox leftselect;
	private CheckBox rightselect;
	private CheckBox lengthselect;
	private CheckBox seccheck;
	private CheckBox ttscheck;
	private int mAppWidgetId =  AppWidgetManager.INVALID_APPWIDGET_ID;
	private WidgetConfiguration config;
	
	private View.OnClickListener clickHandler;
	public static final int[] DEFAULTCOLORS = { 0xffff9900, -1, 0xffff9900 };
	 public static final int THEMEDIALOG = 1;
		
	 private SharedPreferences settings; 	
	 private SharedPreferences.Editor edit;
	 private Dialog cDialog;
	
	@Override
	protected void onCreate(Bundle savedInstanceState) {
		super.onCreate(savedInstanceState);
		// TODO Auto-generated method stub
		setContentView(R.layout.widgetconfiguration);
		
		settings = PreferenceManager.getDefaultSharedPreferences(getBaseContext());
		edit = settings.edit();
		config = TabSettingsHost.getConfig();
		
		
		autoselect = (CheckBox)this.findViewById(R.id.changebyposition);
		leftselect = (CheckBox)this.findViewById(R.id.leftcheck);
		rightselect = (CheckBox)this.findViewById(R.id.rightcheck);
		lengthselect = (CheckBox)this.findViewById(R.id.minlength);
		seccheck = (CheckBox)this.findViewById(R.id.seccheck);
		ttscheck = (CheckBox)this.findViewById(R.id.ttscheck);
		if( config == null)
			lengthselect.setVisibility(View.GONE);
		
	}

	@Override
	protected void onPause() {
		super.onPause();

		try {
			if( cDialog != null)
				cDialog.dismiss();
			
		} catch(Exception e) {}
		
		if( mAppWidgetId  != AppWidgetManager.INVALID_APPWIDGET_ID) {
			
			edit.putBoolean("leftselect"+mAppWidgetId , this.leftselect.isChecked());
			edit.putBoolean("rightselect"+mAppWidgetId , this.rightselect.isChecked());
			edit.putBoolean("autoselect"+mAppWidgetId , this.autoselect.isChecked());
			
			if( config != null)
				edit.putBoolean("minlength"+mAppWidgetId , this.lengthselect.isChecked());
			
			edit.putBoolean("tts"+mAppWidgetId , this.ttscheck.isChecked());
			if(this.seccheck.isChecked())
				edit.putInt("seconds"+mAppWidgetId , 180);
			else
				edit.remove("seconds"+mAppWidgetId);
			edit.commit();
			if( this.ttscheck.isChecked()) {
				Intent checkIntent = new Intent();
				checkIntent.setAction(TextToSpeech.Engine.ACTION_CHECK_TTS_DATA);
				startActivityForResult(checkIntent, MY_DATA_CHECK_CODE);
			}
		}
		
	}
	public final int MY_DATA_CHECK_CODE = 0x11;
	
	protected void onActivityResult(
	        int requestCode, int resultCode, Intent data) {
	    if (requestCode == MY_DATA_CHECK_CODE) {
	        if (resultCode == TextToSpeech.Engine.CHECK_VOICE_DATA_PASS) {
	            // success, create the TTS instance	          
	        } else {
	            // missing data, install it
	            Intent installIntent = new Intent();
	            installIntent.setAction(
	                TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA);
	            startActivity(installIntent);
	        }
	    }
	}

	@Override
	protected void onResume() {	
		super.onResume();
		
		Intent i = getIntent();		  
		Bundle extras = i.getExtras();
		if( extras != null){
			mAppWidgetId = extras.getInt( AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID);
			//Log.w("wsettings", "resumed with extras id"+mAppWidgetId+" extrras"+extras.toString());
		}else if(TabSettingsHost.hasConfig()){
			 mAppWidgetId= TabSettingsHost.getConfig().getID();
			// Log.w("wsettings", "using tabhost id"+mAppWidgetId);
		} else {
			mAppWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID;
			//Log.w("wsettings", "resumed with invalid"+mAppWidgetId);
		}
		
		if( mAppWidgetId  != AppWidgetManager.INVALID_APPWIDGET_ID) {
				
			autoselect.setChecked(settings.getBoolean("autoselect"+mAppWidgetId, true));
			leftselect.setChecked(settings.getBoolean("leftselect"+mAppWidgetId, true));
			rightselect.setChecked(settings.getBoolean("rightselect"+mAppWidgetId, true));			
			ttscheck.setChecked(settings.getBoolean("tts"+mAppWidgetId, false));
			
			if( config != null)
				lengthselect.setChecked( settings.getBoolean("minlength"+mAppWidgetId, config.isSmallFormat()));
			
			seccheck.setChecked(settings.contains("seconds"+mAppWidgetId));
		
			int defaultColor = DEFAULTCOLORS[settings.getInt("theme"+mAppWidgetId, 1)-1];
			int textColor = defaultColor;  
		
			
			if( settings.contains("textColor"+mAppWidgetId)) {
				textColor = settings.getInt("textColor"+mAppWidgetId, defaultColor );
			} else if( extras != null && extras.containsKey("textColor") ){
				textColor = extras.getInt("textColor");
			}
			
		TextView v = (TextView)findViewById(R.id.color1);
		v.setTextColor(textColor);
		
	    
		
		int theme = settings.getInt("theme"+mAppWidgetId, 1);
		int img = R.drawable.sl_tavla_t1;
		switch(theme) {
			case(1):
				img = R.drawable.sl_tavla_t1;
				break;
			case(2):
				img = R.drawable.sl_tavla_t2;
				break;
			case(3):
				img = R.drawable.sl_tavla_t3;
				break;				
		}
		
		ImageView iv = (ImageView)findViewById(R.id.img1);  		    	
	    iv.setImageResource(img);
	
		}
		
		 clickHandler = new View.OnClickListener() {
	        	public void onClick(View v) {
	        		int theme = 1;
	        		int img = -1;
	        		switch(v.getId()) {
	        			case(R.id.theme1):
	        				theme = 1;
	        				img = R.drawable.sl_tavla_t1;
	        				break;
	        			case(R.id.theme2):
	        				theme = 2;
	        				img = R.drawable.sl_tavla_t2;
	        				break;
	        			case(R.id.theme3):
	        				theme = 3;
	        				img = R.drawable.sl_tavla_t3;
	        				break;				
	        		}
	        		edit.putInt("theme"+mAppWidgetId, theme);
	        		
	        		int textColor =DEFAULTCOLORS[ theme -1];
	        		edit.putInt("textColor"+mAppWidgetId, textColor);
		        	
	        		
	        		
	        		TextView tv = (TextView)findViewById(R.id.color1);
	        		tv.setTextColor(textColor);		
	        		
	        		edit.commit();
	        		
	        		ImageView iv = (ImageView)findViewById(R.id.img1);  		    	
	    		    iv.setImageResource(img);
	        		
	        		cDialog.dismiss();
	        		dismissDialog(THEMEDIALOG);	

	        	}
	        };
		
	}
		
	public void changeColor(View target) {
		ColorPickerDialog.OnColorChangedListener v = new ColorPickerDialog.OnColorChangedListener() {
			@Override
			public void colorChanged(int color) {
				if( color != 0) {
					edit.putInt("textColor"+mAppWidgetId, color);
					edit.commit();
					TextView v = (TextView) findViewById(R.id.color1);
					v.setTextColor(color);
					}
			}
		};
		int defaultColor = DEFAULTCOLORS[settings.getInt("theme"+mAppWidgetId, 1)-1];
		int textColor  =settings.getInt("textColor"+mAppWidgetId, defaultColor );
	
		ColorPickerDialog d = new ColorPickerDialog(this, v, textColor);
		d.show();
	}

	
	public void changeLook(View target) {
        	  tryCreateDialog();
    }
	
	 private void tryCreateDialog() {
		showDialog(THEMEDIALOG);
	 }

	 
	 protected Dialog onCreateDialog(int id) {
		 	
		 	try { cDialog.dismiss(); } catch (Exception e) {};
		 
		    Dialog dialog = null;
		    switch(id) {
		    case THEMEDIALOG:
		   	 		dialog = new Dialog(this);
		   	 		dialog.setTitle(R.string.theme);
		   	 		dialog.setContentView(R.layout.stylechoose);
		   	 	
		   	 	
		   	 		((ImageView)dialog.findViewById(R.id.theme1)).setOnClickListener(clickHandler);
		   	 		((ImageView)dialog.findViewById(R.id.theme2)).setOnClickListener(clickHandler);
		   	 		((ImageView)dialog.findViewById(R.id.theme3)).setOnClickListener(clickHandler);
		   	 		cDialog = dialog;
		   	 	break;
		    default:
		        dialog = null;
		    }
		    return dialog;
		}

	
	
}
