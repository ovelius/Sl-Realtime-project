package se.poochoo;

import android.os.Bundle;
import android.preference.PreferenceFragment;

/**
 * Created by Theo on 2013-09-24.
 */
public  class SettingsFragment extends PreferenceFragment {
    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Load the preferences from an XML resource
        addPreferencesFromResource(R.xml.preferences);
    }

}
