package se.locutus.sl.realtidhem;





import java.util.HashSet;
import java.util.Locale;
import java.util.TreeSet;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.Dialog;

import android.app.ProgressDialog;
import android.appwidget.AppWidgetManager;

import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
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
import android.widget.TextView;
import android.widget.Toast;


public class StopConfiguration extends Activity  {
	
	private SharedPreferences.Editor edit;
	private SharedPreferences settings;
	private Dialog cDialog;

	private boolean successFul = false;
	private boolean reconfigure = false;
	private Bundle state = new Bundle();
	private int mAppWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID;
	private int stationIndex = 0;
	private int widgetSize = WidgetConfiguration.WIDGET_SIZE_NORMAL;
	private boolean wasCreated = false;	
	private CustomAutoComplete autoText;
	private String[] TRAFFICTYPENAMES;
	
	public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
    	wasCreated = true;
        Intent intent = getIntent();
        Bundle extras = intent.getExtras();
        setContentView(R.layout.stopconfiguration);
        TRAFFICTYPENAMES =this.getResources().getStringArray(R.array.trafficTypes);
        settings =PreferenceManager.getDefaultSharedPreferences(getBaseContext());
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
            mAppWidgetId = extras.getInt( AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID);
            state.putAll(extras);	           
        }
        
        if(  savedInstanceState != null){
        	state.putAll(savedInstanceState);
        }
        
    	if( TabSettingsHost.hasConfig() )
    		this.widgetSize = TabSettingsHost.getConfig().getWidgetType();
    	else 
    		this.widgetSize = state.getInt("widgetSize");
        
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
					
					EditText t = (EditText)findViewById(R.id.customNameText);
					t.setText(name);
					TextView tt = (TextView)findViewById(R.id.customName);
					tt.setText(name);
					
	  		    	edit.putString("sid"+getWidgetSuffix(), sid);		
					edit.putString("stationName"+getWidgetSuffix(),name);
					edit.putString("stationRealName"+getWidgetSuffix(),name);
	  		  		edit.commit();
				}
			}
        });
    	this.showDialogs();
 }

	@Override
	protected void onResume() {
		super.onResume();
		if( !wasCreated ) {
			setResult(RESULT_OK,new Intent());
			finish();
			return;
		}
		if( settings.getBoolean("showIntro", true)) {
			 final Dialog dialog = new Dialog(this);
	         dialog.setContentView(R.layout.intro);
	         dialog.setTitle(R.string.introDialog);
	         dialog.setCancelable(true);
	         Button button = (Button) dialog.findViewById(R.id.Button01);
	         button.setOnClickListener(new OnClickListener() {
	         @Override
	             public void onClick(View v) {
	        	     CheckBox b = (CheckBox)dialog.findViewById(R.id.notagain);
	                 if(b.isChecked()) {
	                	 edit.putBoolean("showIntro", false);
	                	 edit.commit();
	                 }
	        	     dialog.cancel();
	             }
	         });
	         dialog.show();
		}
		
		
		
	}
	

	@Override
	protected void onPause() {
		// TODO Auto-generated method stub
		super.onPause();
		try {
			if( cDialog != null)
				cDialog.dismiss();
			
		} catch(Exception e) {}
		if( !wasCreated)
			this.finish();
		this.wasCreated = false;
	}
	
	
	   public void  doFinish() {
			if( !reconfigure) {
				edit.putInt("stopCount"+StopConfiguration.this.mAppWidgetId, stationIndex+1);	
			}  
		   	Intent resultValue = new Intent();
		   	resultValue.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, mAppWidgetId);                   
		
		   	if( successFul ) {
				edit.commit();
				setResult(RESULT_OK,resultValue);
			}

	             
	        if( cDialog!= null  )
	        	cDialog.dismiss();
	        
	      
	       
	       
			finish();
	    	
	    }		  
@Override
protected void onDestroy() {
	super.onDestroy();
	
	if( this.cDialog != null)
		cDialog.dismiss();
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

	public void searchStation(View target) {
		
		 if(!settings.contains("ttype"+getWidgetSuffix())){
			 Toast.makeText(this, "Du måste välja trafiktyp först!", Toast.LENGTH_SHORT).show(); 
			 return;
		 }
		
		  showView(R.id.autocomplete_station);
		  hideView(R.id.img2);
		  hideView(R.id.station);
		  autoText.setText("");
		  autoText.setTrafficType(settings.getInt("ttype"+getWidgetSuffix(), 0));
		  
		  
		  Toast.makeText(this, getResources().getString(R.string.patience), Toast.LENGTH_LONG).show();
		  
		  Runnable r = new Runnable(){ public void run() {
			  		try {
						Thread.sleep(50);
					} catch (InterruptedException e) {
						// TODO Auto-generated catch block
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
	
	public void changeDeps(View target) {
		if(!settings.contains("sid"+getWidgetSuffix() )) {
			Toast.makeText(this, "Du måste välja hållplats först!", Toast.LENGTH_SHORT).show(); 
			return;
		}
		loadData(settings.getString("sid"+getWidgetSuffix(), null));
    }
	
	public void changeType(View target) {
		askTrafficType();
    }
	
	public void OKClick(View target) {
		hadeAndSaveCustomName();
		if( !reconfigure && !successFul ) {
			Toast.makeText(this, this.getResources().getString(R.string.configError), Toast.LENGTH_SHORT).show();
		} else
		doFinish();
    }
	private String getWidgetSuffix(){
		return stationIndex ==0 ? String.valueOf(mAppWidgetId) : stationIndex+"_"+mAppWidgetId;
	}
	public void hideAutoText() {
			setText(R.id.deps, "");
	    	showView(R.id.deps);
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
	
	private void showDialogs() {
		reconfigure = state.containsKey("reconfigure");
	    stationIndex = state.getInt("stationIndex",0);

	    if( settings.contains("stationRealName"+getWidgetSuffix()))
	    	setText(R.id.station,settings.getString("stationRealName"+getWidgetSuffix(),this.getResources().getString(R.string.chooseStop)));
	    else
	    	setText(R.id.station,settings.getString("stationName"+getWidgetSuffix(),this.getResources().getString(R.string.chooseStop) ));
	    
	    setText(R.id.customNameText,settings.getString("stationName"+getWidgetSuffix(),this.getResources().getString(R.string.chooseStop) ));
	    setText(R.id.customName,settings.getString("stationName"+getWidgetSuffix(),this.getResources().getString(R.string.chooseStop) ));
	    
	    if( settings.contains("dep"+getWidgetSuffix())) {
	    	showView(R.id.depsView);
	    	setText(R.id.deps,settings.getString("dep"+getWidgetSuffix(),"").replaceAll("%20", " "));	    	
	    } else
	    if( settings.contains("sname"+getWidgetSuffix())) {
	    	showView(R.id.depsView);
	    	setText(R.id.deps,settings.getString("sname"+getWidgetSuffix(),this.getResources().getString(R.string.chooseDeps) ));	    	
	    }

	    if (settings.contains("ttype"+getWidgetSuffix())) {
	    	showView(R.id.typeView);
	    	int ttype = ContentExtractors.typeToIndex(settings.getInt("ttype"+getWidgetSuffix(),0));
	    	setText(R.id.type,TRAFFICTYPENAMES[ttype] );	    	
	    }
	    if( widgetSize == WidgetConfiguration.WIDGET_SIZE_BALL) {
	    	edit.putInt("ttype"+getWidgetSuffix(),ContentExtractors.COMBINED);
	    
	    }
	    if( reconfigure ) {
	    	 disableView(R.id.typeView, R.id.typeViewImg);
	    	 disableView(R.id.stationView, R.id.img2);    	
    	}        
        if( mAppWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
        	 showSettingsDialog();
        	 return;
        }
        int ttype = settings.getInt("ttype"+getWidgetSuffix(),-1);
        if( settings.contains("sid"+getWidgetSuffix())) {
	        if(ttype == ContentExtractors.COMBINED ) {
	        	successFul =  settings.contains("dep"+getWidgetSuffix()); 	
	        } else if(ttype != -1) {
	        	successFul =  settings.contains("sindex"+getWidgetSuffix()); 
	        }
        }
        
        if( !reconfigure && !successFul) {
        	if( settings.contains("sid"+getWidgetSuffix()))
        		showView(R.id.typeView);
        	if( settings.contains("ttype"+getWidgetSuffix()))
        		showView(R.id.depsView);
        }
	    
	}
	
	private void showSettingsDialog(){
		AlertDialog.Builder alertbox = new AlertDialog.Builder(this);
    	alertbox.setMessage(R.string.errorStartHelper);
    	alertbox.setTitle(R.string.errorStart);
    	alertbox.setNegativeButton(getBaseContext().getResources().getText(R.string.ok),  new DialogInterface.OnClickListener() {
    		public void onClick(DialogInterface arg0, int arg1) {
    			arg0.dismiss();
    			StopConfiguration.this.finish();
    		}
    	});
    	
    	cDialog = alertbox.show();
	}
	

	@Override
	protected void onSaveInstanceState(Bundle outState) {
		outState.putAll(state);
		outState.remove("reconfigure");
		outState.remove(AppWidgetManager.EXTRA_APPWIDGET_ID);
	
	}
	

	
	@Override
	protected void onStop() {
		super.onStop();
		try {
			if( cDialog != null)
				cDialog.dismiss();
				
		} catch(Exception e) {}
	}


	

	
	 private void askTrafficType() {
		        AlertDialog.Builder builder = new AlertDialog.Builder(StopConfiguration.this);
		  		builder.setTitle(R.string.choosetransport);
		  		builder.setItems(TRAFFICTYPENAMES, new DialogInterface.OnClickListener() {
		  		    public void onClick(DialogInterface dialog, int item) {	
		  		    	switch( item ) { 	
		  		    		case 0: 
		  		    			edit.putInt("ttype"+getWidgetSuffix() ,ContentExtractors.METRO);
		  		    			break;
		  		    		case 1:
		  		    			edit.putInt("ttype"+getWidgetSuffix() ,ContentExtractors.COMBINED);
		  		    			break;
		  		    	}
		  		    	
		  		     	edit.remove("dep"+getWidgetSuffix());	  		     
		  		     	edit.remove("sindex"+getWidgetSuffix());
		  		     	edit.remove("sname"+getWidgetSuffix());
	
		  		    	
		  		    	setText(R.id.type,TRAFFICTYPENAMES[item]);	  		    	
		  		    	setText(R.id.deps,StopConfiguration.this.getResources().getString(R.string.chooseOne));
		  		    	
		  		    	
		  		    	edit.commit();
		  		    	showView(R.id.depsView);		 
		  		    	dialog.dismiss();			  		    	
		  		    }
		  		});
		  		cDialog = builder.show();
	 }
	 
	 
	 
	
	 
	 public void loadData(final String sid) {
		 if( cDialog != null ) {
				cDialog.dismiss();
				cDialog = null;
			}
		 
		 cDialog = ProgressDialog.show(StopConfiguration.this, StopConfiguration.this.getString(R.string.wait), StopConfiguration.this.getString(R.string.loading), true,false);
		 cDialog.show();
		 
		 (new Thread() { public void run() {	    		
		 
			 int trafficTypeIndex = settings.getInt("ttype"+getWidgetSuffix(),0);
			 Log.w("Sl widget", "Ttype:"+trafficTypeIndex);
	  	
			 String nurl;
	  		 if(trafficTypeIndex== ContentExtractors.COMBINED)
	  			nurl = UpdateService.URL+"F?sid="+sid+"&t="+trafficTypeIndex+"&a="+UpdateService.getAPIVersion();
	  		 else
	  			nurl = UpdateService.URL+"F?sid="+sid+"&names=on&t="+trafficTypeIndex+"&a="+UpdateService.getAPIVersion();	
	  		 
			 ContentLoader c = new ContentLoader(false);
			 final String data = c.loadUrl(nurl, true,false);	
			 Log.v("Sl widget", "Loading from URL"+nurl);
		    			  		    	
			if( cDialog != null ) {
				cDialog.dismiss();
				cDialog = null;
			}
			StopConfiguration.this.runOnUiThread(new Runnable() { public void run() { StopConfiguration.this.selectLine(data, null); }});
			
		 }}).start();
	 }
	  
	  public void selectLine(String data, String[] extra) {
			 if( data == null || data.equals("")) {
				 AlertBoxHelper.displayAlertBox(this, R.string.error, R.string.dataLoadError);
				 return;
			 }
			
			 final int trafficTypeIndex = settings.getInt("ttype"+this.getWidgetSuffix(),0);

			Log.w("sl widget ", "got data:"+data);
		    String[] names = ContentExtractors.parseNameSplitJSON(data);
		    		 
		    if( names == null || names.length == 0) {
		    	AlertBoxHelper.displayAlertBox(this, R.string.error, R.string.dataLoadError);
		    	return;
		    }
		    edit.putString("stationCounty"+getWidgetSuffix(), names[1]); 
		    edit.putString("stationShort"+getWidgetSuffix(), names[0]);
		    String[] pos = ContentExtractors.parseNameLatLongJSON(data);
		    if( pos != null) {
		    	edit.putString("lat"+getWidgetSuffix(), pos[0]);
		    	edit.putString("lng"+getWidgetSuffix(), pos[1]);
		    }
		    if(trafficTypeIndex == ContentExtractors.COMBINED) 			 
				SelectDepartures(data,extra);
			else
				SelectMetroLine(data);
	  }
	  
	  private void SelectMetroLine(final String data) {
		  	final CharSequence[] items=   ContentExtractors.parseLineSelectJSON(data,ContentExtractors.METRO);
			if( items == null || items.length == 0) {
				try { 
					cDialog = AlertBoxHelper.displayAlertBox(this, R.string.error, R.string.trafficConnectionError);
				} catch(Exception e) { finish(); }	
	        	return;
			}	
					
	  		AlertDialog.Builder builder = new AlertDialog.Builder(StopConfiguration.this);
	  		builder.setTitle(R.string.confirmTransport);
	  		builder.setItems(items,  new DialogInterface.OnClickListener() {
	  		 public void onClick(DialogInterface dialog, int item) {  	
	  		        edit.putInt("sindex"+getWidgetSuffix(), item);
	  		        String sname = (String)items[item];
	  		        
	  		        
	  		    	TextView v = (TextView)StopConfiguration.this.findViewById(R.id.deps);
	  		    	v.setText(sname);
	                edit.putString("sname"+getWidgetSuffix(), sname);
	  		  	  		
	  		       dialog.dismiss();
	  		       successFul = true;
	  		       edit.commit(); 
	  		    }
	  		});		  	
		try {cDialog  = builder.show(); } catch(Exception e) { }
	  }
	  
	  private void SelectDepartures(final String data,String[] extra) {
			 
		 if( settings.contains("dep"+this.getWidgetSuffix())) {
			 String dep = settings.getString("dep"+this.getWidgetSuffix(), "");
			 if(dep.contains("&")) {
				 dep = ContentExtractors.parseDepsFromLegacyFormat(dep.substring(1));
			 }
			 extra = dep.split(",");
		 }

		final CharSequence[] items;
		CharSequence[] loadeditems=ContentExtractors.parseDeptSelectJSON(data);
		if( loadeditems == null || loadeditems.length == 0) {
			 AlertBoxHelper.displayAlertBox(this, R.string.error, R.string.departureError);
			 return;
		}
		final boolean[] selected;
		
		 TreeSet<String> allDepartures = new TreeSet<String>();
		 HashSet<String> currentSelected = new HashSet<String>();
		 if(extra != null) {
			 for( String e: extra) {
				 String v =  android.net.Uri.decode(e); 
				 currentSelected.add(v);
				 allDepartures.add(v);
			 }
		 }
		 for( CharSequence e: loadeditems) {
			 String s = (String)e;
			 if(!" ".equals(s))
			 allDepartures.add(s);
		 }

		 items = new CharSequence[allDepartures.size()];
		 selected= new boolean[allDepartures.size()];
		 int c = 0;
		 for(String e : allDepartures) {
			 items[c] =e;
			 if( currentSelected.contains(e)) {
				 selected[c] = true;
			 }
			 c++;
		 }
 	
		if( items == null || items.length == 0) {
			 AlertBoxHelper.displayAlertBox(this, R.string.error, R.string.departureError);
			 return;
		}
		AlertDialog.Builder builder = new AlertDialog.Builder(StopConfiguration.this);
  		builder.setTitle(R.string.departures);
  		builder.setMultiChoiceItems(items, selected, new DialogInterface.OnMultiChoiceClickListener() {					
			@Override
			public void onClick(DialogInterface dialog, int which, boolean isChecked) {
				selected[which] = isChecked;
			}
		});
  		
  		builder.setNegativeButton(R.string.abort,  new DialogInterface.OnClickListener() {
    		public void onClick(DialogInterface arg0, int arg1) {
    			arg0.dismiss();
    			
    		}
    	});
  		
  		builder.setPositiveButton(R.string.ok,  new DialogInterface.OnClickListener() {
    		public void onClick(DialogInterface arg0, int arg1) {
    			HashSet<String> h = new HashSet<String>();
    			StringBuilder deps = new StringBuilder();
    			int c = 0;
    			for(int i = 0; i<selected.length; i++) {
    				String dep = (String)items[i];
	    			if (selected[i] && !h.contains(dep)) {
	    				if(c>0) deps.append(",");
	    				deps.append(android.net.Uri.encode(dep));
	    				h.add(dep);
	    				c++;
	    			}
    			}
    			
    			if (c==0) {
    				Toast.makeText(StopConfiguration.this,StopConfiguration.this.getResources().getText(R.string.chooseOne),Toast.LENGTH_LONG).show();
    				return;
    			}
    			edit.putString("dep"+getWidgetSuffix(), deps.toString());
    			setText(R.id.deps,deps.toString().replaceAll("%20", " "));
  		    	edit.commit();
  		        successFul = true;		  		        
    		}
    	});
  		
  		Toast.makeText(StopConfiguration.this,StopConfiguration.this.getResources().getText(R.string.departureshelper),Toast.LENGTH_LONG).show();
  		try { cDialog = builder.show(); } catch(Exception e) { this.finish();}			
	}
}