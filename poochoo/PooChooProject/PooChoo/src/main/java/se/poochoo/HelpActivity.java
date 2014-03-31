package se.poochoo;

import android.app.Activity;
import android.os.Bundle;

import android.view.View;
import android.widget.Toast;
import android.app.Activity;
import android.os.Bundle;
import android.view.GestureDetector;
import android.view.GestureDetector.OnGestureListener;
import android.view.MotionEvent;
import android.widget.TextView;
import android.widget.Toast;



/**
 * Created by Theo on 2013-09-18.
 */
public class HelpActivity extends Activity {

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // The activity is being created.
        setContentView(R.layout.activity_help);
    }

    private void showToast(final String message) {
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                Toast.makeText(
                        HelpActivity.this, message, Toast.LENGTH_LONG)
                        .show();
            }
        });
    }



}
