package se.locutus.sl.realtidhem.activity;


import java.util.Locale;

import se.locutus.sl.realtidhem.ColorPickerDialog;
import se.locutus.sl.realtidhem.CustomAutoComplete;
import se.locutus.sl.realtidhem.R;
import se.locutus.sl.realtidhem.util.AlertBoxHelper;

import android.app.Activity;
import android.app.Dialog;
import android.appwidget.AppWidgetManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.PackageManager.NameNotFoundException;
import android.net.wifi.WifiManager;
import android.os.Bundle;
import android.preference.PreferenceManager;
import android.util.Log;
import android.view.KeyEvent;
import android.view.View;
import android.view.View.OnClickListener;
import android.view.inputmethod.InputMethodManager;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;


public class HomeStopConfiguration extends Activity  {
	
	private SharedPreferences.Editor edit;
	private SharedPreferences settings;
	private Dialog cDialog;
	private View.OnClickListener clickHandler;
	private boolean successFul = false;
	private boolean reconfigure = false;
	private Bundle state = new Bundle();
	private int mAppWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID;
	private CustomAutoComplete autoText;
	private boolean wifi = false;

	public static final int[] DEFAULTCOLORS = { 0xffff9900, -1, 0xffff9900 };

	
	@Override
  public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Intent intent = getIntent();
        Bundle extras = intent.getExtras();
        
        setContentView(R.layout.homeconfiguration);


        settings = HomeTabsSettings.settings == null ? PreferenceManager.getDefaultSharedPreferences(this) : HomeTabsSettings.settings;
        edit = settings.edit();
        
        autoText = (CustomAutoComplete) findViewById(R.id.autocomplete_station);
        ArrayAdapter<String> adapter = new ArrayAdapter<String>(this, R.layout.textview, new String[] {""});
        autoText.setAdapter(adapter);

        if(settings.contains("locale")) {
			Locale locale = new Locale(settings.getString("locale", "sv"));
			Locale.setDefault(locale);
			android.content.res.Configuration config = new android.content.res.Configuration();
			config.locale = locale;
			getBaseContext().getResources().updateConfiguration(config,
			      getBaseContext().getResources().getDisplayMetrics());
		}

        if (extras != null) {
        	//Log.w("Sl widget", "Extra size:"+extras.size());
            mAppWidgetId = extras.getInt( AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID);
            state.putAll(extras);	           
        }
        
        if(  savedInstanceState != null){
        	state.putAll(savedInstanceState);
        }
        
        autoText.setOnItemClickListener(new AdapterView.OnItemClickListener(){

			@Override
			public void onItemClick(AdapterView<?> arg0, View arg1,
					int arg2, long arg3) {
				
				String name = arg0.getAdapter().getItem(arg2).toString();
				String sid = autoText.getSid(name);
				if( sid != null) {
					
					setText(R.id.station, name);

					InputMethodManager imm = (InputMethodManager)getSystemService(Context.INPUT_METHOD_SERVICE);
					imm.hideSoftInputFromWindow(autoText.getWindowToken(), 0);
					
					hideAutoText();

						HomeStopConfiguration.this.successFul = true;						
					
						edit.putBoolean("homeWidget"+getWidgetSuffix(),true);
				
				
	  		    	edit.putString("sid"+getWidgetSuffix(), sid);		
        			edit.putString("stationName"+getWidgetSuffix(),"resa till "+name);
        			edit.putString("stationRealName"+getWidgetSuffix(),name);
        			
        			setText(R.id.customName,"resa till "+name);
        			setText(R.id.customNameText,"resa till "+name);
	        		//edit.putString("sname"+getWidgetSuffix(), name);
	  		  		edit.commit();
	  		  		Toast.makeText(HomeStopConfiguration.this, getString(R.string.pressBack), Toast.LENGTH_SHORT).show();
				}
			}
        	
        });
        
	
        clickHandler = new View.OnClickListener() {
        	@Override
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
        		edit.putInt("theme"+HomeStopConfiguration.this.getWidgetSuffix(), theme);
        		
        		int textColor = HomeStopConfiguration.DEFAULTCOLORS[ theme -1];
        		edit.putInt("textColor"+HomeStopConfiguration.this.getWidgetSuffix(), textColor);
	        	
        		
        		
        		TextView tv = (TextView) HomeStopConfiguration.this.findViewById(R.id.color1);
        		tv.setTextColor(textColor);		
        		
        		edit.commit();
        		
        		ImageView iv = (ImageView)HomeStopConfiguration.this.findViewById(R.id.img1);  		    	
    		    iv.setImageResource(img);
        		
        		cDialog.dismiss();
        		HomeStopConfiguration.this.dismissDialog(THEMEDIALOG);	

        	}
        };

        
        WifiManager wifi = (WifiManager)getSystemService(Context.WIFI_SERVICE);
        this.wifi = wifi.isWifiEnabled();
        
        
        if(checkVersion()) {
			
		} else {
		
			if(settings.getBoolean("showHomeIntro", true)) {
				final Dialog dialog = new Dialog(this);
				dialog.setContentView(R.layout.homeintro);
				dialog.setTitle(R.string.introDialog);
				dialog.setCancelable(true);
				Button button = (Button) dialog.findViewById(R.id.Button01);
				button.setOnClickListener(new OnClickListener() {
					@Override
					public void onClick(View v) {
						CheckBox b = (CheckBox)dialog.findViewById(R.id.notagainhome);
						if(b.isChecked()) {
							edit.putBoolean("showHomeIntro", false);
							edit.commit();
						}						
						dialog.cancel();
						onResume();
					}
				});
				dialog.show();
			}
			
		}	
		
		if( !this.wifi) {
			Runnable r = new Runnable() { @Override
      public void run() {onResume();}};
			cDialog = AlertBoxHelper.displayAlertBox(this, R.string.warning,  R.string.wifi,r);
		}
		

       
 }

	
	
	
	@Override
	protected void onResume() {
		super.onResume();
		
		 reconfigure = state.containsKey("reconfigure");   
		    setText(R.id.station,settings.getString("stationName"+getWidgetSuffix(),this.getResources().getString(R.string.chooseStop) ));
		    if( reconfigure ) {
		    	 disableView(R.id.typeView, R.id.typeViewImg);
		    	 disableView(R.id.stationView, R.id.img2);    	
	    	}

	
		
		int defaultColor = DEFAULTCOLORS[settings.getInt("theme"+HomeStopConfiguration.this.getWidgetSuffix(), 1)-1];
		int textColor = defaultColor;  
		Intent i = this.getIntent();
		Bundle extras = i.getExtras();
			
		if( settings.contains("textColor"+getWidgetSuffix())) {
			textColor = settings.getInt("textColor"+getWidgetSuffix(), defaultColor );
		} else if( extras != null && extras.containsKey("textColor") ){
			textColor = extras.getInt("textColor");
		}
		
		if( settings.contains("stationName"+getWidgetSuffix())) {
			String n = settings.getString("stationName"+getWidgetSuffix(), null);
			this.setText(R.id.customName, n);
			this.setText(R.id.customNameText, n);
			this.setText(R.id.station, n);
		}
		
		if( settings.contains("stationRealName"+getWidgetSuffix())){
			String n = settings.getString("stationRealName"+getWidgetSuffix(), null);
			this.setText(R.id.station, n);
		}
		
		
		
		TextView v = (TextView) HomeStopConfiguration.this.findViewById(R.id.color1);
		v.setTextColor(textColor);
		
		int theme = settings.getInt("theme"+HomeStopConfiguration.this.getWidgetSuffix(), 1);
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
		
		ImageView iv = (ImageView)HomeStopConfiguration.this.findViewById(R.id.img1);  		    	
	    iv.setImageResource(img);
	
		
	}
	
	public void changeCustomName(View target) {
		  EditText tv = (EditText)findViewById(R.id.customNameText);
		  showView(R.id.customNameText);
		  hideView(R.id.customName);
		  hideView(R.id.customNameImg);
		  
			try {
				Thread.sleep(50);
			} catch (InterruptedException e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
			}
		  
			tv.requestFocus();
			InputMethodManager imm = (InputMethodManager)getSystemService(Context.INPUT_METHOD_SERVICE);
	  		imm.showSoftInput(tv, 0);
	  }
	  private void hadeAndSaveCustomName() {
		  if(findViewById(R.id.customNameText).getVisibility() == View.VISIBLE) {
			  String text = ((EditText)findViewById(R.id.customNameText)).getText().toString();
		  	hideView(R.id.customNameText);
		  	showView(R.id.customNameImg);
		  	showView(R.id.customName);
		  	setText(R.id.customName, text);
		  	edit.putString("stationName"+getWidgetSuffix(), text);
		  	edit.commit();
		  }
	  }
	  @Override
	  public boolean onKeyDown(int keyCode, KeyEvent event) {
	      if (keyCode == KeyEvent.KEYCODE_BACK) {
	    	  if(findViewById(R.id.customNameText).getVisibility() == View.VISIBLE) {
	    		  hadeAndSaveCustomName(); 
	    	  } else {
	    		  this.finish();
	    	  } 
	          return true;
	      }
	      return super.onKeyDown(keyCode, event);
	  }
	@Override
	protected void onPause() {
		// TODO Auto-generated method stub
		super.onPause();
		try {
			if( cDialog != null)
				cDialog.dismiss();
			
		} catch(Exception e) {}
		
		Log.e("SL", "Pausing homesettings..successful:"+successFul+" id:"+ mAppWidgetId );
		
		if( this.isFinishing()) {
			Log.e("SL", "Finishing homesettings..");  	   
			edit.putInt("stopCount"+HomeStopConfiguration.this.mAppWidgetId, 1);	

		            
		
		   	if( successFul ) {
				edit.commit();
				this.getIntent().putExtra("ok", true);
			}	
		}
		
	}
	
	
	
		  @Override
		protected void onDestroy() {
			super.onDestroy();
			
			if( this.cDialog != null)
				cDialog.dismiss();
		}
	   
	   
	public void changeColor(View target) {
		ColorPickerDialog.OnColorChangedListener v = new ColorPickerDialog.OnColorChangedListener() {
			@Override
			public void colorChanged(int color) {
				if( color != 0) {
					edit.putInt("textColor"+getWidgetSuffix(), color);
					edit.commit();
					TextView v = (TextView) HomeStopConfiguration.this.findViewById(R.id.color1);
					v.setTextColor(color);
					}
			}
		};
		int defaultColor = DEFAULTCOLORS[settings.getInt("theme"+HomeStopConfiguration.this.getWidgetSuffix(), 1)-1];
		int textColor  =settings.getInt("textColor"+getWidgetSuffix(), defaultColor );
	
		ColorPickerDialog d = new ColorPickerDialog(this, v, textColor);
		d.show();
	}

	
	public void changeLook(View target) {
        	  tryCreateDialog();
    }
	

	public void searchStation(View target) {
		 
		showView(R.id.autocomplete_station);
		  hideView(R.id.img2);
		  hideView(R.id.station);
		  autoText.setText("");
		  autoText.setTrafficType(settings.getInt("ttype"+getWidgetSuffix(), 0));
		  
		  
		  Toast.makeText(this, getResources().getString(R.string.patience), Toast.LENGTH_LONG).show();
		  
		  Runnable r = new Runnable(){ @Override
      public void run() {
			  		try {
						Thread.sleep(25);
					} catch (InterruptedException e) {
						e.printStackTrace();
					}
			  		autoText.requestFocus();
			  		InputMethodManager imm = (InputMethodManager)getSystemService(Context.INPUT_METHOD_SERVICE);
			  		imm.showSoftInput(autoText, 0);
			  } 
		  };
		  
		  this.runOnUiThread(r);		  
  }
	
	public boolean onKeyPreIme(int keyCode, KeyEvent event) {
		if( autoText.getVisibility() != View.VISIBLE) {
	    if (keyCode == KeyEvent.KEYCODE_BACK && 
	        event.getAction() == KeyEvent.ACTION_UP) {
	            hideAutoText();
	            return true;
	    }
		}
		return super.dispatchKeyEvent(event);
	}	


	
	

	private String getWidgetSuffix(){
		return  String.valueOf(mAppWidgetId);
	}

	
	
	public void hideAutoText() {
			showView(R.id.station);
	    	hideView(R.id.autocomplete_station);
	    	showView(R.id.img2);  	
	}
	
	
		        
	private void hideView(int id) {
		View v = findViewById(id);
		
			v.setVisibility(View.GONE);
	}
	
	private void showView(int id) { 
		View v = findViewById(id);
	
			v.setVisibility(View.VISIBLE);
	}
	
	private void setText(int id, String text){
		TextView v = (TextView)findViewById(id);
		v.setText(text);
	}
	
	private void disableView(int id, int img) {
		View v = findViewById(id);
		v.setClickable(false);
		hideView(img);
	}
	
	


	@Override
	protected void onSaveInstanceState(Bundle outState) {
		outState.putAll(state);
		outState.remove("reconfigure");
		outState.remove(AppWidgetManager.EXTRA_APPWIDGET_ID);
	}
	

	@Override
	protected void onStop() {
		// TODO Auto-generated method stub
		super.onStop();
		try {
			if( cDialog != null)
				cDialog.dismiss();	
		} catch(Exception e) {}
		//Log.w("sl widget ", "STOP");
	}



	private boolean checkVersion() {
		final String storedVersion =  settings.getString("version", "");
		PackageInfo pInfo = null;
		try {
			pInfo = getPackageManager().getPackageInfo(this.getPackageName(), PackageManager.GET_META_DATA);
			} catch (NameNotFoundException e) {
				e.printStackTrace();
			}   
	    final String version = pInfo.versionName;
	   
        if( !version.equals(storedVersion) ) { 
        	Runnable r = new Runnable() { @Override
          public void run() { onResume() ; }};
        	cDialog = AlertBoxHelper.displayAlertBox(this, R.string.versionTitle, R.string.versionText, r);
        	edit.putString("version", version);
        	edit.commit();
        	return true;
        } else {
        	return false;
        }    	
	}

	 
	 public static final int THEMEDIALOG = 1;

	 private void tryCreateDialog() {
			 HomeStopConfiguration.this.showDialog(THEMEDIALOG);
	 }
	
	 
	 @Override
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