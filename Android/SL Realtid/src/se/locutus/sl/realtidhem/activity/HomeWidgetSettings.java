package se.locutus.sl.realtidhem.activity;

import se.locutus.sl.realtidhem.R;
import android.os.Bundle;
import android.preference.PreferenceActivity;

public class HomeWidgetSettings extends  PreferenceActivity{
    @Override
    public void onCreate(Bundle savedInstanceState) {
      super.onCreate(savedInstanceState);
      setContentView(R.layout.settings);
      addPreferencesFromResource(R.layout.homeperf);
    }
}
