package se.poochoo;

import android.app.Activity;
import android.os.Bundle;
import android.view.View;
import android.widget.RadioButton;
import android.widget.Toast;

/**
 * Created by Theo on 2013-09-18.
 */
public class SettingsActivity extends Activity {
    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // The activity is being created.
        setContentView(R.layout.activity_settings);
    }
    @Override
    protected void onStart() {
        super.onStart();
        // The activity is about to become visible.
    }
    @Override
    protected void onResume() {
        super.onResume();
        // The activity has become visible (it is now "resumed").
    }
    @Override
    protected void onPause() {
        super.onPause();
        // Another activity is taking focus (this activity is about to be "paused").
    }
    @Override
    protected void onStop() {
        super.onStop();
        // The activity is no longer visible (it is now "stopped")
    }
    @Override
    protected void onDestroy() {
        super.onDestroy();
        // The activity is about to be destroyed.
    }

    public void settings_language_radiobutton_clicked(View view) {
        // Is the button now checked?
        boolean checked = ((RadioButton) view).isChecked();

        // Check which radio button was clicked
        switch(view.getId()) {
            case R.id.settings_language_radiobutton1:
                if (checked)
                    showToast("English language");
                    break;
            case R.id.settings_language_radiobutton2:
                if (checked)
                    showToast("English language");
                    break;
        }
    }

    public void settings_theme_radiobutton_clicked(View view) {
        // Is the button now checked?
        boolean checked = ((RadioButton) view).isChecked();

        // Check which radio button was clicked
        switch(view.getId()) {
            case R.id.settings_theme_radiobutton1:
                if (checked)
                    showToast("Light theme");
                break;
            case R.id.settings_theme_radiobutton2:
                if (checked)
                    showToast("Dark theme");
                break;
        }
    }

    public void settings_debug_radiobutton_clicked(View view) {
        // Is the button now checked?
        boolean checked = ((RadioButton) view).isChecked();

        // Check which radio button was clicked
        switch(view.getId()) {
            case R.id.settings_debug_radiobutton1:
                if (checked)
                    showToast("turn on debug");
                break;
            case R.id.settings_debug_radiobutton2:
                if (checked)
                    showToast("turn off debug");
                break;
        }
    }

    private void showToast(final String message) {
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                Toast.makeText(
                        SettingsActivity.this, message, Toast.LENGTH_LONG)
                        .show();
            }
        });
    }

}
