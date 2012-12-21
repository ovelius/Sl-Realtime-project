package se.locutus.sl.realtidhem.popups;

import java.util.ArrayList;

import se.locutus.sl.realtidhem.R;
import se.locutus.sl.realtidhem.SLLocationListener;
import se.locutus.sl.realtidhem.StopAdapter;
import se.locutus.sl.realtidhem.config.HomeWidgetConfiguration;
import se.locutus.sl.realtidhem.config.WidgetConfiguration;
import se.locutus.sl.realtidhem.service.UpdateService;
import se.locutus.sl.realtidhem.util.ContentExtractors;
import se.locutus.sl.realtidhem.util.ContentLoader;

import android.app.Activity;
import android.appwidget.AppWidgetManager;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.preference.PreferenceManager;
import android.view.View;
import android.widget.AdapterView;
import android.widget.AdapterView.OnItemClickListener;
import android.widget.ArrayAdapter;
import android.widget.ListView;
import android.widget.Toast;


public class CloseConfig extends Activity implements OnItemClickListener{

  // TODO: make this configurable.
  public static int EXPIRE_TIME = 20*60*1000;
  private UpdateService service;

  private ArrayList<StopAdapter.StopInfo> stopList;

  private String[] depNames;
  private String[] subNames ;
  private String tempSid; 
  private String tempName;

  private boolean setStop = false;

  private int widgetid;
  private WidgetConfiguration config;

  private OnItemClickListener metroClicker = new OnItemClickListener() {
    @Override
    public void onItemClick(AdapterView<?> arg0, View arg1, int index, 
        long arg3) {
      SharedPreferences settings = 
          PreferenceManager.getDefaultSharedPreferences(getBaseContext());
      if (config == null) finish();
      config.setTempData(settings, tempName, null, index, 
                         System.currentTimeMillis() + EXPIRE_TIME, tempSid);
      String text = "Låst till hållplatsen " + tempName + 
                    " avgång tunnelbana " + subNames[index] + 
                    " i tjugo minuter";
      Toast.makeText(CloseConfig.this, text, Toast.LENGTH_LONG).show();
      finish();
    }
  };
  private OnItemClickListener depClicker = new OnItemClickListener() {
  @Override
  public void onItemClick(AdapterView<?> arg0, View arg1, int index,
        long arg3) {
    SharedPreferences settings = 
        PreferenceManager.getDefaultSharedPreferences(getBaseContext());
    if (config == null) finish();

    String d1 = android.net.Uri.encode((String)depNames[index]);
    config.setTempData(settings, tempName, d1, -1,
                       System.currentTimeMillis() + EXPIRE_TIME, tempSid);
    String text = "Låst till hållplatsen " + tempName +
                  " avgång " + depNames[index] +
                  " i tjugo minuter";
    Toast.makeText(CloseConfig.this, text, Toast.LENGTH_LONG).show();
    finish();
    }
  };

  @Override
  protected void onCreate(Bundle savedInstanceState) {
    super.onCreate(savedInstanceState);
    this.setContentView(R.layout.tempconfig);

    service = UpdateService.getInstance(this);
    if (service == null) {
      finish();
      return;
    };

    final SLLocationListener location = service.getLocationListener();

    new Thread() {
      public void run() {
        String url = UpdateService.URL + "P?lat=" + 
            location.getLat() + "&lng=" + 
            location.getLng();
        ContentLoader loader = new ContentLoader(false);
        String data = loader.loadUrl(url);

        final String[] names  = ContentExtractors.getArrayFromJSON(data, 
                                                                   "names");
        String[] sids = ContentExtractors.getArrayFromJSON(data, "sids");
        String[] types = ContentExtractors.getArrayFromJSON(data, "types");

        stopList = new ArrayList<StopAdapter.StopInfo>();
        for (int i = 0; i < names.length; ++i) {
          stopList.add(new StopAdapter.StopInfo(names[i], sids[i], 
                       Integer.parseInt(types[i])));
        }
        CloseConfig.this.runOnUiThread(
        new Thread() {
          public void run() {
            if (names == null || names.length == 0) {
              Toast.makeText(CloseConfig.this, CloseConfig.this.getResources().getString(R.string.nonear), Toast.LENGTH_LONG).show();
              finish();
            } else {
              findViewById(R.id.progress).setVisibility(View.GONE);
              ListView stops = (ListView)findViewById(R.id.liststops);
              stops.setAdapter(new StopAdapter(CloseConfig.this, R.layout.liststop,stopList));
              stops.setOnItemClickListener(CloseConfig.this);
              stops.setVisibility(View.VISIBLE);
            }
          }
        });
    }}.start();

    if (getIntent().hasExtra(AppWidgetManager.EXTRA_APPWIDGET_ID)) {
      this.widgetid = getIntent()
          .getExtras()
          .getInt(AppWidgetManager.EXTRA_APPWIDGET_ID);
    } else {
      finish();
    }
    setStop = getIntent().hasExtra("setStop");
    if (setStop) {
      // TODO: i18n
      String text = "Din position är inte tillräckligt noggran " + 
                   "för att hitta en bra resa. Du måste välja avresehållplats.";
      Toast.makeText(CloseConfig.this, text, Toast.LENGTH_LONG).show();
    }

    if (service != null) {
      String msg = service.getIdleTextMessage();
      config = service.getConfigFromId(this.widgetid);
      if (msg != null)
        setTitle(msg);
    } else {
      finish();
    }
  }

  @Override
  public void onItemClick(AdapterView<?> arg0, View arg1, int index,
                          long arg3) {
    tempSid = stopList.get(index).sid;
    tempName = stopList.get(index).name;
    final boolean loadMetro = stopList.get(index).type != 1;

    if (setStop) {
      HomeWidgetConfiguration c = (HomeWidgetConfiguration)config;
      c.setManualFrom(Long.valueOf(tempSid));
      c.setDataAge(UpdateService.STALE_TIMEOUT);
      finish();
      return;
    }

    ListView stops = (ListView)findViewById(R.id.liststops);
    stops.setVisibility(View.GONE);
    findViewById(R.id.progress).setVisibility(View.VISIBLE);

    new Thread() { public void run() {
      String url2 = UpdateService.URL + "F?rt&sid=" + 
            tempSid + "&t=" + ContentExtractors.COMBINED + "&a=" + 
            UpdateService.getAPIVersion();
      ContentLoader loader = new ContentLoader(false);
      if (loadMetro) {
        String url1 = UpdateService.URL + "F?sid=" + tempSid + "&t=" + 
            ContentExtractors.METRO + "&a=" + UpdateService.getAPIVersion();
        String subs = loader.loadUrl(url1);
        subNames = ContentExtractors.getArrayFromJSON(subs, "subwayNames");
      }
      String departures = loader.loadUrl(url2);
      depNames = ContentExtractors.getArrayFromJSON(departures, "allDep");

      CloseConfig.this.runOnUiThread(new Thread() { public void run() {
        ListView metroList = (ListView)findViewById(R.id.listmetro);
        findViewById(R.id.progress).setVisibility(View.GONE);
        ListView depList = (ListView)findViewById(R.id.listdepartures);

        int len = 0;
        if (subNames != null &&  subNames.length > 0) {
          metroList.setAdapter(
              new ArrayAdapter<String>(CloseConfig.this,
                  R.layout.textview, subNames));
          metroList.setOnItemClickListener(metroClicker);
          metroList.setVisibility(View.VISIBLE);
          len += subNames.length;
          findViewById(R.id.metroText).setVisibility(View.VISIBLE);
        } 
        if (depNames  != null &&  depNames.length > 0) {
          depList.setAdapter(
              new ArrayAdapter<String>(CloseConfig.this, R.layout.textview,
                  depNames));
          depList.setOnItemClickListener(depClicker);
          depList.setVisibility(View.VISIBLE);
          len += depNames.length;
          findViewById(R.id.depTextHour).setVisibility(View.VISIBLE);
        }
        if( len == 0) {
          Toast.makeText(CloseConfig.this, 
              CloseConfig.this.getResources().getString(R.string.nodep),
              Toast.LENGTH_LONG).show();
          finish();
        }
      }});
    }}.start();
  }
}
