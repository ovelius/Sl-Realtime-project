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
public class HelpActivity extends Activity implements OnGestureListener {
    GestureDetector detector;
    TextView ddds;
    boolean firstScrollTouch = true;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // The activity is being created.
        setContentView(R.layout.activity_help);
        detector=new GestureDetector(this);
        ddds = (TextView) findViewById(R.id.ddds);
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

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        return detector.onTouchEvent(event);
    }
    @Override
    public boolean onDown(MotionEvent e) {
        //Toast.makeText(getApplicationContext(), "OnDown Gesture", 100).show();
        return false;
    }
    @Override
    public boolean onFling(MotionEvent e1, MotionEvent e2, float velocityX,
                           float velocityY) {
        //Toast.makeText(getApplicationContext(), "Fling Gesture", 100).show();
        return false;
    }
    @Override
    public void onLongPress(MotionEvent e) {
        //Toast.makeText(getApplicationContext(), "Long Press Gesture", 100).show();
    }
    @Override
    public boolean onScroll(MotionEvent e1, MotionEvent e2, float distanceX,
                            float distanceY) {
        //TODO:
        float distances =  e2.getY() - e1.getY();
        ddds.setText("Distance: " + distances );

        if(distances > 200){
            if (firstScrollTouch){
                Toast.makeText(getApplicationContext(), "You've scrolled far enough! This far: " + distances, 100).show();
                firstScrollTouch = false;
            }
        } else {
            firstScrollTouch = true;
        }
        return true;
    }

    @Override
    public void onShowPress(MotionEvent e) {
        //Toast.makeText(getApplicationContext(), "Show Press gesture", 100).show();
    }
    @Override
    public boolean onSingleTapUp(MotionEvent e) {
        //Toast.makeText(getApplicationContext(), "Single Tap Gesture", 100).show();
        return false;
    }

}
