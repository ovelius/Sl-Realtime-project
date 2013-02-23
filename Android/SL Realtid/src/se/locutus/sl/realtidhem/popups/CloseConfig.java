package se.locutus.sl.realtidhem.popups;

import java.util.ArrayList;

import se.locutus.sl.realtidhem.CustomAutoComplete;
import se.locutus.sl.realtidhem.R;
import se.locutus.sl.realtidhem.StopAdapter;
import se.locutus.sl.realtidhem.service.UpdateService;
import se.locutus.sl.realtidhem.util.ContentExtractors;
import se.locutus.sl.realtidhem.util.ContentLoader;
import se.locutus.sl.realtidhem.widgetproviders.RealtimeWidgetGenericProvider;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.appwidget.AppWidgetManager;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.AdapterView;
import android.widget.AdapterView.OnItemClickListener;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;


@SuppressLint("DefaultLocale")
public class CloseConfig extends Activity implements OnItemClickListener{

  private ArrayList<StopAdapter.StopInfo> stopList;

  private String[] depNames;
  private String[] subNames ;
  private String selectedSid; 
  private String selectedName;
  private int selectedType;

  private CustomAutoComplete autoText;
  private int widgetid;
  private boolean stopOnly;
  private boolean sendServiceIntent;

  @Override
  protected void onCreate(Bundle savedInstanceState) {
    super.onCreate(savedInstanceState);
    setContentView(R.layout.tempconfig);

    Intent intent = getIntent();

    if (!intent.hasExtra("lat") || !intent.hasExtra("lng") || 
        !intent.hasExtra(AppWidgetManager.EXTRA_APPWIDGET_ID)) {
      setResult(RESULT_CANCELED);
      Log.w(CloseConfig.class.toString(), "Starting without correct intent extras");
      finish();
    }

    widgetid = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, -1);
    double lat = intent.getDoubleExtra("lat", 0.0);
    double lng = intent.getDoubleExtra("lng", 0.0);
    stopOnly = intent.getBooleanExtra("stopOnly", false);

    if (intent.hasExtra("toastMessage")) {
      Toast.makeText(CloseConfig.this, intent.getStringExtra("toastMessage"), Toast.LENGTH_LONG).show();
    }
    if (intent.hasExtra("title")) {
      setTitle(intent.getStringExtra("title"));
    }

    sendServiceIntent = intent.getBooleanExtra("sendServiceIntent", false);
    autoText = (CustomAutoComplete) findViewById(R.id.autocomplete_station);
    ArrayAdapter<String> adapter = new ArrayAdapter<String>(this, R.layout.textview, new String[] {""});
    autoText.setAdapter(adapter);

    autoText.setOnItemClickListener(new AdapterView.OnItemClickListener(){
      @Override
      public void onItemClick(AdapterView<?> arg0, View arg1,
          int index, long arg3) {
        String name = arg0.getAdapter().getItem(index).toString();
        String sid = autoText.getSid(name);
        if (sid != null) {
          InputMethodManager imm =
              (InputMethodManager)getSystemService(Context.INPUT_METHOD_SERVICE);
          imm.hideSoftInputFromWindow(autoText.getWindowToken(), 0);

          selectedSid = sid;
          selectedName = name;
          selectedType = 0; // Not supported.
          handleStopSelected();
        }
      }
    });

    final String url = UpdateService.URL + "P?lat=" + lat + "&lng=" + lng;

    new Thread() {
      public void run() {
        ContentLoader loader = ContentLoader.newContentLoader();
        String data = loader.loadUrl(url);

        final String[] names  = ContentExtractors.getArrayFromJSON(data, "names");
        String[] sids = ContentExtractors.getArrayFromJSON(data, "sids");
        String[] types = ContentExtractors.getArrayFromJSON(data, "types");

        stopList = new ArrayList<StopAdapter.StopInfo>();
        if (names != null) {
          for (int i = 0; i < names.length; ++i) {
            stopList.add(new StopAdapter.StopInfo(names[i], sids[i], 
                         Integer.parseInt(types[i])));
          }
        } else {
          Log.w(CloseConfig.class.toString(), "No stop names in data: " + data);
        }

        CloseConfig.this.runOnUiThread(new Thread() {
          public void run() {
            if (names == null || names.length == 0) {
              Toast.makeText(CloseConfig.this, 
                             CloseConfig.this.getResources().getString(R.string.nonear),
                             Toast.LENGTH_LONG).show();
              finish();
              return;
            }
            findViewById(R.id.progress).setVisibility(View.GONE);
            ListView stops = (ListView)findViewById(R.id.liststops);
            stops.setAdapter(new StopAdapter(CloseConfig.this, R.layout.liststop, stopList));
            stops.setOnItemClickListener(CloseConfig.this);
            findViewById(R.id.chooseStop).setVisibility(View.VISIBLE);
          }
        });
    }}.start();
  }

  private OnItemClickListener metroClicker = new OnItemClickListener() {
    @Override
    public void onItemClick(AdapterView<?> arg0, View arg1, int index, 
        long arg3) {
      Intent result = new Intent();
      result.putExtra("sid", selectedSid);
      result.putExtra("stationName", selectedName);
      result.putExtra("metroIndex", index);
      result.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetid);
      CloseConfig.this.setResult(RESULT_OK, result);
      finish();
    }
  };

  private OnItemClickListener depClicker = new OnItemClickListener() {
    @Override
    public void onItemClick(AdapterView<?> arg0, View arg1, int index,
          long arg3) {
      String d1 = android.net.Uri.encode((String)depNames[index]);
      Intent result = new Intent();
      result.putExtra("sid", selectedSid);
      result.putExtra("stationName", selectedName);
      result.putExtra("departure", d1);
      result.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetid);
      CloseConfig.this.setResult(RESULT_OK, result);
      finish();
      }
    };

  @Override
  public void onItemClick(AdapterView<?> arg0, View arg1, int index,
                          long arg3) {
    selectedSid = stopList.get(index).sid;
    selectedName = stopList.get(index).name;
    selectedType = stopList.get(index).type;
    handleStopSelected();
  }

  private void handleStopSelected() {
    if (stopOnly) {
      Intent result = new Intent();
      result.putExtra("sid", selectedSid);
      result.putExtra("stationName", selectedName);
      result.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetid);
      if (sendServiceIntent) {
        result.setClass(this, UpdateService.class);
        result.setAction(RealtimeWidgetGenericProvider.ACTION_UPDATE_WIDGET);
        startService(result);
      }
      setResult(RESULT_OK, result);
      finish();
    } else {
      final boolean loadMetro =  selectedType != 1;

      findViewById(R.id.chooseStop).setVisibility(View.GONE);
      findViewById(R.id.progress).setVisibility(View.VISIBLE);

      final String departuresUrl = String.format("%sF?rt&sid=%s&t=%d", UpdateService.URL,
          selectedSid, ContentExtractors.COMBINED);
      final String metroUrl = String.format("%sF?rt&sid=%s&t=%d", UpdateService.URL,
          selectedSid, ContentExtractors.METRO);

      Thread loadAndDisplayData = new Thread() { public void run() {

        ContentLoader loader = ContentLoader.newContentLoader();
        if (loadMetro) {
          String result = loader.loadUrl(metroUrl);
          subNames = ContentExtractors.getArrayFromJSON(result, "subwayNames");
        }
        String departures = loader.loadUrl(departuresUrl);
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
          if (len == 0) {
            Toast.makeText(CloseConfig.this, 
                CloseConfig.this.getResources().getString(R.string.nodep),
                Toast.LENGTH_LONG).show();
            finish();
          }
        }});
      }};
      loadAndDisplayData.start();
    }
  }
}
