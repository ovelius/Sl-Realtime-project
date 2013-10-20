package se.poochoo;

import android.app.Activity;
import android.os.Bundle;

import android.content.Intent;
import android.net.Uri;
import android.view.View;
import android.view.View.OnClickListener;
import android.view.View.OnLongClickListener;
import android.widget.Toast;

import com.fima.cardsui.objects.CardStack;
import com.fima.cardsui.views.CardUI;


import java.lang.reflect.Array;
import java.util.ArrayList;
import java.util.List;

import se.poochoo.cardsui.DepartureCard;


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
