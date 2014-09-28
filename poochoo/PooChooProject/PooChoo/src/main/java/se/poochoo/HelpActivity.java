package se.poochoo;

import android.app.Activity;
import android.os.Bundle;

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
}
