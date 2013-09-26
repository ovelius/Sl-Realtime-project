package se.poochoo;

import android.app.Activity;
import android.os.Bundle;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.Menu;
import android.view.View;
import android.view.View.OnClickListener;
import android.view.View.OnLongClickListener;
import android.widget.Toast;

import com.fima.cardsui.objects.CardStack;
import com.fima.cardsui.views.CardUI;

/**
 * Created by Theo on 2013-09-18.
 */
public class HelpActivity extends Activity {
    private CardUI mCardView;
    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // The activity is being created.
        setContentView(R.layout.activity_help);

        mCardView = (CardUI) findViewById(R.id.cardsview);
        mCardView.setSwipeable(true);

        CardStack stack2 = new CardStack();
        stack2.setTitle("REGULAR CARDS");
        mCardView.addStack(stack2);

        // add AndroidViews Cards
        mCardView.addCard(new MyCard("Get the CardsUI view"));
        mCardView.addCardToLastStack(new MyCard("for Android at"));
        MyCard androidViewsCard = new MyCard("www.androidviews.net");
        androidViewsCard.setOnClickListener(new OnClickListener() {

            @Override
            public void onClick(View v) {
                Intent intent = new Intent(Intent.ACTION_VIEW);
                intent.setData(Uri.parse("http://www.androidviews.net/"));
                startActivity(intent);

            }
        });
        androidViewsCard.setOnLongClickListener(new OnLongClickListener() {

            @Override
            public boolean onLongClick(View v) {
                Toast.makeText(v.getContext(), "This is a long click", Toast.LENGTH_SHORT).show();
                return true;
            }

        });
        Intent intent = new Intent(Intent.ACTION_VIEW);
        intent.setData(Uri.parse("http://www.androidviews.net/"));

        mCardView.addCardToLastStack(androidViewsCard);

        CardStack stackPlay = new CardStack();
        stackPlay.setTitle("GOOGLE PLAY CARDS");
        mCardView.addStack(stackPlay);

        // add one card, and then add another one to the last stack.
        mCardView.addCard(new MyCard("Google Play Cards"));
        mCardView.addCardToLastStack(new MyCard("By Androguide & GadgetCheck"));



        // draw cards
        mCardView.refresh();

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
}
