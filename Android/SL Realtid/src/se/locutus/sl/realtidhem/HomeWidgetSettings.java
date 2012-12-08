package se.locutus.sl.realtidhem;


import android.os.Bundle;
import android.preference.PreferenceActivity;




public class HomeWidgetSettings extends  PreferenceActivity{

		
    /** Called when the activity is first created. */
    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.settings);
        addPreferencesFromResource(R.layout.homeperf);
    }

}
