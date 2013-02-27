package se.locutus.sl.realtidhem;

import se.locutus.sl.realtidhem.service.UpdateService;
import se.locutus.sl.realtidhem.util.ContentLoader;

import java.util.HashMap;
import org.json.JSONArray;
import org.json.JSONObject;
import android.app.Activity;
import android.content.Context;
import android.util.AttributeSet;
import android.view.KeyEvent;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.ProgressBar;
import android.widget.TextView;

public class CustomAutoComplete extends AutoCompleteTextView {

  private final String url;
  private final Activity activity;
  private ProgressBar progress;
  private HashMap<String,String> sidMapping = new HashMap<String,String>();
  private Thread fetchThread;
  private int trafficType = 0;

  public String getSid(String arg) {
    return  sidMapping.get(arg);
  }

  public CustomAutoComplete(final Context context, final AttributeSet attrs,
                            final int defStyle) {
    super(context, attrs, defStyle);
    activity = (Activity)context;
    url = UpdateService.URL + "P?q=";
  }

  public CustomAutoComplete(final Context context, final AttributeSet attrs) {
    super(context, attrs);
    activity = (Activity)context;
    url = UpdateService.URL + "P?q=";
  }

  public CustomAutoComplete(final Context context) {
    super(context);
    activity = (Activity)context;
    url = UpdateService.URL + "P?q=";
  }

  public void setTrafficType(int type) {
    trafficType = type;
  }

  private void hideView(int id) {
    View v = activity.findViewById(id);

    if (v != null)
      v.setVisibility(View.GONE);
  }

  private void setText(int id, String text){
    TextView v = (TextView)activity.findViewById(id);

    if (v != null)
      v.setText(text);
  }

  private void showView(int id) {
    View v = activity.findViewById(id);

    if( v != null)
      v.setVisibility(View.VISIBLE);
  }

  public void hideAutoText() {
    setText(R.id.deps, "");
    showView(R.id.deps);
    showView(R.id.station);
    hideView(R.id.autocomplete_station);
    showView(R.id.img2);
  }

  @Override
  public boolean onKeyPreIme(int keyCode, KeyEvent event) {
    if (keyCode == KeyEvent.KEYCODE_BACK &&
        event.getAction() == KeyEvent.ACTION_UP) {
      hideAutoText();
      return true;
    }
    return super.dispatchKeyEvent(event);
  }

  private void setAndDisplayDropDownItems(String[] items) {
    final ArrayAdapter<String> adapter = 
        new ArrayAdapter<String>(CustomAutoComplete.this.getContext(),
                                 R.layout.textview, items);

    Runnable showDropDown = new Runnable() { 
      @Override
      public void run() {
        setAdapter(adapter); 
        CustomAutoComplete.this.showDropDown();
        activity.findViewById(R.id.searching).setVisibility(View.GONE);
      }
    };
    activity.runOnUiThread(showDropDown);
  }

  @Override
  protected void performFiltering(final CharSequence text, final int keyCode) {
    if (progress == null)
      progress = (ProgressBar)activity.findViewById(R.id.searching);

    progress.setVisibility(0);
    fetchThread = new Thread() {
      @Override
      public void run() {
        try {
          ContentLoader c = ContentLoader.newContentLoader();
          String url = CustomAutoComplete.this.url +
                       android.net.Uri.encode(text.toString());

          if( CustomAutoComplete.this.trafficType != 0) {
            url = url + "&t=" + trafficType;
          }
          String data = c.loadUrl(url);

          JSONObject o = new JSONObject(data);
          JSONArray j = o.getJSONArray("suggestions");
          String items[] = new String[j.length()];
          String[] sids = new String[j.length()];
          for(int i = 0; i<j.length(); i++) {
            JSONObject obj =j.getJSONObject(i);
            items[i] = obj.getString("name");
            sids[i] = obj.getString("sid");
            sidMapping.put(items[i], sids[i] );
          }
          c.shutdown();
          if (fetchThread.equals(this)) {
            setAndDisplayDropDownItems(items);
          }
        } catch (Exception e) {
        }
      }
    };
    fetchThread.start();
  }
}