package se.locutus.sl.realtidhem.popups;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

import se.locutus.sl.realtidhem.DeviationMessageFilter;
import se.locutus.sl.realtidhem.R;
import se.locutus.sl.realtidhem.util.AlertBoxHelper;


import android.app.ListActivity;
import android.os.Bundle;
import android.preference.PreferenceManager;
import android.view.View;
import android.widget.AdapterView;
import android.widget.AdapterView.OnItemClickListener;
import android.widget.ArrayAdapter;

public class DeviationContext extends ListActivity {
	
  private HashMap<String,String> deviations = new HashMap<String,String>();
  private ArrayList<String> items = new ArrayList<String>();
	
  @Override
  protected void onCreate(Bundle savedInstanceState) {
    super.onCreate(savedInstanceState);
    setContentView(R.layout.deviationdialog);
    Bundle b = getIntent().getExtras();
		
    for(String key : b.keySet()) {
      deviations.put(key, b.getString(key));
      items.add(b.getString(key));
		}
		setListAdapter(new ArrayAdapter<String>(this, R.layout.textview,items));
		
		getListView().setOnItemClickListener(new OnItemClickListener() {
      @Override
			public void onItemClick(AdapterView<?> arg0, View arg1, int index,
					long arg3) {
        String value = items.get(index);
        for (Map.Entry<String, String> e : deviations.entrySet()) {
          if(e.getValue().equals(value)) {
            if (index < items.size()) {
              items.remove(index);
              DeviationMessageFilter.dismissDeviation(
					        PreferenceManager.getDefaultSharedPreferences(DeviationContext.this),
					        e.getKey());
					  }
            if(items.size() == 0) {
              DeviationContext.this.finish();
            } else {
              setListAdapter(new ArrayAdapter<String>(DeviationContext.this,
                  R.layout.textview,items));
						}
					}
				}
			}
		});
		AlertBoxHelper.displayOnTimeAlertBox(this, R.string.deviations, R.string.deviationhelper);
	}
	
  public void Close(View target) {
    for(String key : deviations.keySet()) {
      DeviationMessageFilter.dismissDeviation(
          PreferenceManager.getDefaultSharedPreferences(DeviationContext.this),
          key);
    }
    finish();
  }
}
