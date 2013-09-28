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
    private CardUI mCardView;
    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // The activity is being created.
        setContentView(R.layout.activity_help);

        mCardView = (CardUI) findViewById(R.id.cardsview);
        mCardView.setSwipeable(true);

       // CardStack stack2 = new CardStack();
        //stack2.setTitle("REGULAR CARDS");
       // mCardView.addStack(stack2);

        // add AndroidViews Cards
        /*mCardView.addCard(new MyCard("Get the CardsUI view"));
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

        mCardView.addCardToLastStack(new MyPlayCard("Google Play",
                "This card mimics the new Google play cards look", "#33b6ea",
                "#33b6ea", true, false));

        mCardView
                .addCardToLastStack(new MyPlayCard(
                        "Menu Overflow",
                        "The PlayCards allow you to easily set a menu overflow on your card.\nYou can also declare the left stripe's color in a String, like \"#33B5E5\" for the holo blue color, same for the title color.",
                        "#e00707", "#e00707", false, true));

        // add one card
        mCardView
                .addCard(new MyPlayCard(
                        "Different Colors for Title & Stripe",
                        "You can set any color for the title and any other color for the left stripe",
                        "#f2a400", "#9d36d0", false, false));

        mCardView
                .addCardToLastStack(new MyPlayCard(
                        "Set Clickable or Not",
                        "You can easily implement an onClickListener on any card, but the last boolean parameter of the PlayCards allow you to toggle the clickable background.",
                        "#4ac925", "#222222", true, true));*/

        final int typeImage[] = {
                R.drawable.icon_traffic_subway,
                R.drawable.icon_traffic_bus,
                R.drawable.icon_traffic_tram,
                R.drawable.icon_traffic_train,
                R.drawable.icon_traffic_unknown
        };

        final String timeText[] = {
                "3",
                "4",
                "5",
                "6",
                "7"
        };

        final String stationText[] = {
                "Ale stenar",
                "Bargatan 7",
                "Claussons gata",
                "Diagonalgatan",
                "Efterslantarvagen"
        };

        final String directionText[] = {
                "13 Tjotahiti",
                "21 Norge",
                "37 Norsborg",
                "45 Tyskland",
                "55 Vinby"
        };

        final String messageText[] = {
                "Inget meddelande",
                "Late because of zombies",
                "Late because of killerbats",
                "Late because of sharknado",
                "Late because of phiranhaconda"
        };

        final String rowDebugText[] = {
                "Everything seems to be working fine",
                "Think we might need more tests",
                "Everything seems to be working fine",
                "Everything seems to be working fine",
                "Everything seems to be working fine"
        };

        final DepartureCard [] CardHolder;
        CardHolder = new DepartureCard[rowDebugText.length];

        for (int i = 0; i < rowDebugText.length; i++){
            final int indexNumber = i;

            CardHolder[indexNumber] = new DepartureCard(
                    typeImage[indexNumber],
                    timeText[indexNumber],
                    stationText[indexNumber],
                    directionText[indexNumber],
                    messageText[indexNumber],
                    rowDebugText[indexNumber]
            );
            String myData = "extra data";
            CardHolder[indexNumber].setData(myData);
            CardHolder[indexNumber].setOnClickListener(new OnClickListener() {
                @Override
                public void onClick(View v) {
                    String theString = (String) CardHolder[indexNumber].getData();
                    showToast("typeImage: " + typeImage[indexNumber] +
                            " timeText: " + timeText[indexNumber] +
                            " stationText: " + stationText[indexNumber] +
                            " directionText: " + directionText[indexNumber] +
                            " messageText: " + messageText[indexNumber] +
                            " rowDebugText: " + rowDebugText[indexNumber] +
                            " Extra data: " + theString);
                    showToast("Something pressed!");
                }
            });
            mCardView.addCard(CardHolder[i]);

        }


        /*final DepartureCard androidViewsCard = new DepartureCard(
                typeImage[i],
                timeText[i],
                stationText[i],
                directionText[i],
                messageText[i],
                rowDebugText[i]
        );
        String myData = "extra data";
        androidViewsCard.setData(myData);
        androidViewsCard.setOnClickListener(new OnClickListener() {
            @Override
            public void onClick(View v) {
                String theString = (String) androidViewsCard.getData();
                showToast("Extra data: " + theString);
            }
        });
       mCardView.addCard(androidViewsCard);*/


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
