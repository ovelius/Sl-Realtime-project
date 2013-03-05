package se.locutus.sl.realtidhem.activity;

import se.locutus.sl.realtidhem.R;

import android.os.Bundle;
import android.preference.PreferenceActivity;

public class GlobalSettings extends  PreferenceActivity{

@SuppressWarnings("deprecation")
@Override
  public void onCreate(Bundle savedInstanceState) {
    super.onCreate(savedInstanceState);
    setContentView(R.layout.settings);
    addPreferencesFromResource(R.layout.perf);
    this.getPreferenceScreen().getPreference(0);
  }
}
