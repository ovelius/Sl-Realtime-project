package se.locutus.sl.realtidhem.activity;

import java.io.File;
import java.util.ArrayList;
import java.util.Locale;
import se.locutus.sl.realtidhem.R;
import se.locutus.sl.realtidhem.StopAdapter;
import se.locutus.sl.realtidhem.config.ConfigurationManager;
import se.locutus.sl.realtidhem.config.FileSettings;
import se.locutus.sl.realtidhem.config.HomeWidgetConfiguration;
import se.locutus.sl.realtidhem.config.WidgetConfiguration;
import se.locutus.sl.realtidhem.popups.RealtimeContextActivity;
import se.locutus.sl.realtidhem.service.UpdateService;
import se.locutus.sl.realtidhem.util.AlertBoxHelper;

import android.app.AlertDialog;
import android.app.ListActivity;
import android.appwidget.AppWidgetManager;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.PackageManager.NameNotFoundException;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.preference.PreferenceManager;
import android.util.Log;
import android.view.ContextMenu;
import android.view.ContextMenu.ContextMenuInfo;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.AdapterView;
import android.widget.AdapterView.OnItemClickListener;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.Toast;

public class ListStops extends ListActivity {

  private boolean restartService = true;
  private long launchTime;
  private int index =-1;
  private int mAppWidgetId;
  private int widgetSize;
  private int type = -1;

  @Override
  protected void onCreate(Bundle savedInstanceState) {
    super.onCreate(savedInstanceState);
    setContentView(R.layout.reconfigure);

    SharedPreferences settings = PreferenceManager.getDefaultSharedPreferences(getBaseContext());   

    if (settings.contains("locale")) {
      Locale locale = new Locale(settings.getString("locale", "sv"));
      Locale.setDefault(locale);
      android.content.res.Configuration config = new android.content.res.Configuration();
      config.locale = locale;
      getBaseContext().getResources().updateConfiguration(config,
            getBaseContext().getResources().getDisplayMetrics());
    }

    ListView lv = getListView();
    lv.setOnItemClickListener(new OnItemClickListener() {
      @Override
      public void onItemClick(AdapterView<?> parent, View view,
          int position, long id) {
        if (launchTime+600 < System.currentTimeMillis() && TabSettingsHost.hasConfig()) {
          index = position;
          parent.showContextMenu();
        }
      }
    });

    Intent intent = getIntent();
    mAppWidgetId = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,
                                      AppWidgetManager.INVALID_APPWIDGET_ID);
    type = intent.getIntExtra("type",-1);
    widgetSize = intent.getIntExtra("widgetSize", WidgetConfiguration.WIDGET_SIZE_NORMAL);

    registerForContextMenu(getListView());
    if (!checkVersion()) {
      rateDialog();
    }
  }

  @Override
  protected void onResume() {
    super.onResume();
    refreshList();
    SharedPreferences settings = PreferenceManager.getDefaultSharedPreferences(getBaseContext());
    WidgetConfiguration config = TabSettingsHost.getConfig();

    if (config == null) {
      Toast.makeText(this, getResources().getString(R.string.addStop),
                     Toast.LENGTH_SHORT).show();
      mAppWidgetId = getIntent().getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,
                                             AppWidgetManager.INVALID_APPWIDGET_ID);
    } else {
      widgetSize = settings.getInt("widgetSize"+config.getID(), WidgetConfiguration.WIDGET_SIZE_NORMAL); 
    }
    launchTime =  System.currentTimeMillis();
  }


  @Override
  protected void onPause() {
    WidgetConfiguration config = TabSettingsHost.getConfig();
    super.onPause();
    if (isFinishing()) {
      if (config != null) {
        SharedPreferences settings = PreferenceManager.getDefaultSharedPreferences(getBaseContext()); 
        SharedPreferences.Editor edit = settings.edit();
        edit.putInt("widgetSize"+config.getID(), widgetSize);
        edit.commit();
      }
      if (restartService) {
        this.restartService();
      }
    }
    index = -1;
  }

  private void setConfigurationOK() {
    SharedPreferences settings = PreferenceManager.getDefaultSharedPreferences(getBaseContext());
    SharedPreferences.Editor edit = settings.edit();
    edit.putBoolean("configurationOK"+mAppWidgetId , true);
    edit.commit();
  }

  private void reloadConfigureList() {
    SharedPreferences settings = PreferenceManager.getDefaultSharedPreferences(getBaseContext());
    WidgetConfiguration config = new WidgetConfiguration(settings, mAppWidgetId, ListStops.this);

    TabSettingsHost.setConfig(config);
    refreshList(); 

    Intent resultValue = new Intent();
    resultValue.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, mAppWidgetId);  
    if (getParent() == null)
      setResult(RESULT_OK, resultValue);
    else
      getParent().setResult(RESULT_OK, resultValue);
    restartService = true;
  }

  private void reconfigureAndRefreshList() {
    new Thread() { @Override
    public void run() {
      try {
        Thread.sleep(200);
      } catch (InterruptedException e) {
        e.printStackTrace();
      }
      SharedPreferences settings = PreferenceManager.getDefaultSharedPreferences(getBaseContext());
      WidgetConfiguration config = TabSettingsHost.getConfig();
      config.reconfigure(settings);
      runOnUiThread(new Runnable() { @Override
      public void run(){ refreshList(); }});
    }}.start();
  }

  @Override
  protected void onActivityResult(int requestCode, int resultCode, Intent data) {
    super.onActivityResult(requestCode, resultCode, data);

    if (resultCode == RESULT_OK) {
      if( mAppWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
        reloadConfigureList();
      } else {
        Toast.makeText(this, R.string.reload, Toast.LENGTH_SHORT).show();
        reconfigureAndRefreshList();
      }
    } else {
      if(TabSettingsHost.hasConfig()) {
        reloadConfigureList();
      }
    }
  }

  private boolean rateDialog() {
    final SharedPreferences settings = PreferenceManager.getDefaultSharedPreferences(getBaseContext());   
    final SharedPreferences.Editor edit = settings.edit();
    final int created = settings.getInt("createdWidgets", 10);
    final int nextRating = settings.getInt("nextRate", 15);

    if (created >= nextRating) {

      AlertDialog.Builder bd = new AlertDialog.Builder(this)
      .setIcon(android.R.drawable.ic_dialog_alert)
      .setTitle(R.string.like).setMessage(R.string.rate)
      .setPositiveButton(R.string.giverating, new DialogInterface.OnClickListener() {
      @Override
      public void onClick(DialogInterface dialog, int whichButton) {
        String pname = this.getClass().getPackage().getName();
        Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id="+pname));
        i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        edit.putInt("nextRate", created+15);
        edit.commit();
        startActivity(i);
        finish();
      }
      })
      .setNeutralButton(R.string.community, new DialogInterface.OnClickListener() {
        @Override
        public void onClick(DialogInterface dialog, int arg1) {
          RealtimeContextActivity.toCommunityPage(ListStops.this);
          /*edit.putInt("nextRate", created+20);
          edit.commit();
          RealtimeContextActivity.donateWindow(settings, );
          dialog.dismiss();*/
        }
      })
      .setNegativeButton(R.string.ratelater, new DialogInterface.OnClickListener() {
        @Override
        public void onClick(DialogInterface dialog, int whichButton) {
          edit.putInt("nextRate", created+20);
          edit.commit();
          dialog.dismiss();
        }
        });
      bd.create().show();

      return true;
    } else {
      edit.putInt("createdWidgets", created+1);
      edit.commit();
    }
    return false;
  }


  private boolean checkVersion() {
    final SharedPreferences settings = PreferenceManager.getDefaultSharedPreferences(getBaseContext());   
    final SharedPreferences.Editor edit = settings.edit();
    final String storedVersion =  settings.getString("version", "");
    PackageInfo pInfo = null;
    try {
      pInfo = getPackageManager().getPackageInfo(this.getPackageName(), PackageManager.GET_META_DATA);
    } catch (NameNotFoundException e) {
      e.printStackTrace();
    }
    final String version = pInfo.versionName;
    if (!version.equals(storedVersion)) { 
      AlertBoxHelper.displayAlertBox(this,R.string.versionTitle, R.string.versionText);
      edit.putString("version", version);
      edit.commit();
      return true;
    } else {
      return false;
    }
  }


  private void reconfigure(int position) {
    WidgetConfiguration config = TabSettingsHost.getConfig();
      Intent i = new Intent(getApplicationContext(),StopConfiguration.class);
      if( type != -1) {
        i.putExtra("theme", 0);
      }
      i.putExtra("type", config.getLocationType(position));
      i.putExtra("sid", config.getLocationSite(position));
    i.putExtra("stationIndex", position);
    i.putExtra("reconfigure", true);
    i.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,  this.mAppWidgetId);
    ListStops.this.startActivityForResult(i, 0);
  }

  @Override
  public void onCreateContextMenu(ContextMenu menu, View v,
      ContextMenuInfo menuInfo) {
    super.onCreateContextMenu(menu, v, menuInfo);
    menu.setHeaderTitle(R.string.contextMenu);
    if(index != -1 && TabSettingsHost.hasConfig()) {
      WidgetConfiguration config = TabSettingsHost.getConfig();
      menu.add(1, R.string.activate, 0, R.string.activate);
      menu.add(1, R.string.edit, 0, R.string.edit);
      if (index != 0) {
        menu.add(1,  R.string.moveup, 0, R.string.moveup);
      }
      if (index != config.locationCount()-1) {
        menu.add(1,  R.string.movedown, 0, R.string.movedown);
      }
      if (UpdateService.activeWidgets() > 1) {
        menu.add(1,  R.string.movetoanother, 0, R.string.movetoanother);
      }
      menu.add(1,  R.string.delete, 0, R.string.delete);
      menu.add(2, R.string.showMap, 0, R.string.showMap);
      menu.add(2,  R.string.reportMail, 0, R.string.reportMail);
    }
  }

  @Override  
  public boolean onCreateOptionsMenu(Menu menu) {  
    if (TabSettingsHost.hasConfig())
      menu.add(0, R.string.saveConfig, 0, R.string.saveConfig);

    menu.add(0, R.string.loadConfig, 0, R.string.loadConfig);
    return super.onCreateOptionsMenu(menu);  
  }

  @Override
  public boolean onMenuItemSelected(int featureId, MenuItem item) {
    final WidgetConfiguration config = TabSettingsHost.getConfig();
    if (config != null && !config.hasIndex(index)) {
      refreshList();
      return true;
    }
    switch (item.getItemId()) {
      case R.string.activate:
        config.setLocationToIndex(index,0.0,0.0);
        Toast.makeText(this, R.string.showTime, Toast.LENGTH_SHORT).show();
        restartService = false;
        this.finish();
        return true;
      case R.string.edit:
        reconfigure(index);
        return true;
      case R.string.showMap:
        double lat = config.getLocationLat(index);
        double lng = config.getLocationLng(index);
        String name = android.net.Uri.encode(config.getLocationName(index));
        String url = "http://maps.google.com/maps?q="+lat+","+lng+"%20("+name+")";          
        Intent map = new Intent("android.intent.action.VIEW", Uri.parse(url));
        map.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(map);
        return true;
      case R.string.reportMail:
        Intent i = new Intent(Intent.ACTION_SEND);  
        i.setType("message/rfc822") ; // use from live device
        i.putExtra(Intent.EXTRA_EMAIL, new String[]{"erik.ovelius@gmail.com"});  
        i.putExtra(Intent.EXTRA_SUBJECT,"SL Realtid: Problem med hållplats "+config.getLocationName(index)+" ("+config.getLocationSite(index)+")");  
        StringBuilder b = new StringBuilder("Typ: ");
        b.append(config.getLocationType(index));
        b.append("\nBeskriv ditt problem.:\n");
        i.putExtra(Intent.EXTRA_TEXT,b.toString());  
        startActivity(Intent.createChooser(i, ""));
        return true;
      case R.string.delete:
        if (config.locationCount() > 1) {
          SharedPreferences settings = PreferenceManager.getDefaultSharedPreferences(getBaseContext());
          ConfigurationManager.removeLocationConfiguration(this, index, this.mAppWidgetId, true);
          config.reconfigure(settings);
          refreshList();
        } else {
          Toast.makeText(this, R.string.deleteHelper, Toast.LENGTH_LONG).show();
        }
        return true;
      case R.string.moveup:
        ConfigurationManager.moveConfiguration(mAppWidgetId, this, index, index -1);
        reconfigureAndRefreshList();
        return true;
      case R.string.movedown:
        ConfigurationManager.moveConfiguration(mAppWidgetId, this, index, index + 1);
        reconfigureAndRefreshList();
        return true;
      case R.string.movetoanother:
        transferConfig();
        return true;
      case R.string.loadConfig: 
        loadConfigFromFile();
        return true;
      case R.string.saveConfig:
        saveConfigToFile();
        return true;
    }
    return false;
  }

  private boolean checkMediaReady() {
    String state = Environment.getExternalStorageState();
    boolean mediaReady = Environment.MEDIA_MOUNTED.equals(state);
    if (!mediaReady) {
      Toast.makeText(ListStops.this, "Minneskort ej tillgängligt", Toast.LENGTH_SHORT).show();
      return false;
    }
    return true;
  }

  private void loadConfigFromFile() {
    if (!checkMediaReady()) {
      return;
    }
    File path = Environment.getExternalStorageDirectory();
    path = new File( path.getAbsolutePath() +"/realtimewidget");
    if (!path.exists())
      path.mkdir();

    File[] all = path.listFiles();
    final String baseDir = path.getAbsolutePath()+"/";
    final ArrayList<String> files = new ArrayList<String>();
    if (all != null)
      for (File f : all) {
        if( f.getName().endsWith(".wcfg")) {
          files.add(f.getName());
        }
      }
    if (files.size() == 0) {
      Toast.makeText(ListStops.this, "Det finns inga sparade konfigurationer!", Toast.LENGTH_SHORT).show();
    }
    AlertDialog.Builder builder = new AlertDialog.Builder(this);
    builder.setTitle("Välj en sparad konfiguration"); 
    builder.setAdapter(new ArrayAdapter<String>(this, R.layout.textview, files),
                       new DialogInterface.OnClickListener() {
      @Override
      public void onClick(DialogInterface dialog, int which) {
        FileSettings n = new FileSettings(baseDir+files.get(which));
        n.setId(mAppWidgetId);

        WidgetConfiguration config = new WidgetConfiguration(n, mAppWidgetId , ListStops.this);
        SharedPreferences settings = PreferenceManager.getDefaultSharedPreferences(getBaseContext()); 
        config.saveTo(settings, false);

        TabSettingsHost.setConfig(config);

        Intent resultValue = new Intent();
        resultValue.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, mAppWidgetId);  
         if (getParent() == null)
           setResult(RESULT_OK,resultValue);
         else
           getParent().setResult(RESULT_OK, resultValue);

        Toast.makeText(ListStops.this, "Konfigurationen laddad från fil", Toast.LENGTH_SHORT).show();
        finish();
      }
    });
    builder.setNegativeButton(R.string.abort,  new DialogInterface.OnClickListener() {
      @Override
      public void onClick(DialogInterface arg0, int arg1) {
        arg0.dismiss();
      }
    });
    builder.show();
  }

  private void saveConfigToFile() {
    final WidgetConfiguration config = TabSettingsHost.getConfig();
    if (!checkMediaReady()) {
      return;
    }
    AlertDialog.Builder alert = new AlertDialog.Builder(this);
    alert.setTitle("Ange filnamn");
    final EditText input = new EditText(this);
    alert.setView(input);
    input.setText("config");

    alert.setPositiveButton("Spara", new DialogInterface.OnClickListener() {
    @Override
    public void onClick(DialogInterface dialog, int whichButton) {
      String value = input.getText().toString();

      File path = Environment.getExternalStorageDirectory();
      path = new File( path.getAbsolutePath() +"/realtimewidget");

      if(!path.exists())
        path.mkdir();

      String fullName = path.getAbsolutePath()+"/"+value+".wcfg";
      Log.e("sl", "Full filename:"+fullName);
      FileSettings n = new FileSettings(fullName);
      config.saveTo(n, true);
      Toast.makeText(ListStops.this, "Konfigurationen sparad till fil "+value, Toast.LENGTH_SHORT).show();
      }
    });
    alert.setNegativeButton(R.string.abort, new DialogInterface.OnClickListener() {
      @Override
      public void onClick(DialogInterface dialog, int whichButton) {
        dialog.dismiss();
      }
    });
    alert.show();
  }

  private void transferConfig() {
    UpdateService service = UpdateService.getInstance();

    if (service == null) {
      return;
    }

    ArrayList<Integer> widgetIds = new ArrayList<Integer>();
    for (int widgetId : service.getAllWidgetKeys()) {
      if (widgetId == mAppWidgetId) continue;
      if (!(service.getWidgetConfiguration(widgetId) instanceof HomeWidgetConfiguration)) {
        widgetIds.add(widgetId);
      }
    }

    if (widgetIds.size()  == 0) {
      return;
    }

    String values[] = new String[widgetIds.size()];
    final int ids[] = new int[widgetIds.size()];

    int count = 0;
    for (int widgetId : widgetIds) {
      WidgetConfiguration config = service.getWidgetConfiguration(widgetId);
      if (config.isBall()) {
        values[count] = "Rund Widget med " +config.locationCount() + " hållplatser";
      } else {
        values[count] = "Normalstor Widget med " +config.locationCount() + " hållplatser";
      }
      ids[count++] = widgetId;
    }
    AlertDialog.Builder builder = new AlertDialog.Builder(this);
    builder.setTitle("Välj en widget"); 
    builder.setAdapter(new ArrayAdapter<String>(this, R.layout.textview, values),
                       new DialogInterface.OnClickListener() {
      @Override
      public void onClick(DialogInterface dialog, int which) {

        int selectedId = ids[which];
        ConfigurationManager.moveConfiguration(ListStops.this, index, mAppWidgetId, selectedId);
        Toast.makeText(ListStops.this, "Hållplatsen flyttad till annan widget",
            Toast.LENGTH_SHORT).show();
        reconfigureAndRefreshList();
      }
    });
    builder.setNegativeButton(R.string.abort,  new DialogInterface.OnClickListener() {
      @Override
      public void onClick(DialogInterface arg0, int arg1) {
        arg0.dismiss();
      }
    });
    builder.show();
  }

  private void refreshList(){
    if (TabSettingsHost.hasConfig()) {
      WidgetConfiguration config = TabSettingsHost.getConfig();
      this.mAppWidgetId = config.getID();
      ArrayList<StopAdapter.StopInfo> items = new ArrayList<StopAdapter.StopInfo>();
      for( int i = 0; i< config.locationCount(); i++) {
        if( config.isMetro(i))
          items.add(new StopAdapter.StopInfo(config.getLocationName(i), "", 2));
        else
          items.add(new StopAdapter.StopInfo( config.getLocationName(i), "", 0));
      }
      setListAdapter(new StopAdapter(this, R.layout.liststop,items));
      setConfigurationOK();
    }
  }

  private void restartService()  {
    Intent i = new Intent(this, UpdateService.class);
    this.stopService(i);
    Intent is = new Intent(this, UpdateService.class);
    is.putExtra("updateLauncher", true);
    this.startService(is);
  }

  public void AddClick(View target) {
    if (launchTime+600 < System.currentTimeMillis()) {
      if(getListAdapter() != null &&  getListAdapter().getCount() > 0) {
        Runnable r = new Runnable(){ @Override
        public void run(){ addLocation(); } };
        AlertBoxHelper.displayOnTimeAlertBox(this,R.string.locationTitle, R.string.locationTooltip, r);
      } else {
        addLocation();
      }
    }
  }

  private void addLocation() {
    WidgetConfiguration config = TabSettingsHost.getConfig();
    Intent i = new Intent(getApplicationContext(),StopConfiguration.class); 
    if (config != null){
      ConfigurationManager.removeLocationNoStopConfiguration(this,  config.locationCount(), config.getID() );
      i.putExtra("stationIndex", config.locationCount());
    } else {
      i.putExtra("stationIndex", 0);
    }
    i.putExtra("type", type);
    i.putExtra("widgetSize", widgetSize);

    i.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, this.mAppWidgetId);
    startActivityForResult(i, 0);
  }
}
