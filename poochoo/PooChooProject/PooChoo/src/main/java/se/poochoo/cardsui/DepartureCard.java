package se.poochoo.cardsui;

/**
 * Created by Theo on 2013-09-27.
 */
import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import com.fima.cardsui.objects.Card;

import se.poochoo.R;

public class DepartureCard extends Card {

    public DepartureCard(int typeimage, String timetext, String stationtext, String directiontext, String messagetext, String rowdebugtext){
        super(typeimage, timetext, stationtext, directiontext, messagetext, rowdebugtext);
    }

    @Override
    public View getCardContent(Context context) {
        View view = LayoutInflater.from(context).inflate(R.layout.card_departure, null);

        ((ImageView) view.findViewById(R.id.typeimage)).setImageResource(typeimage);
        ((TextView) view.findViewById(R.id.timetext)).setText(timetext);
        ((TextView) view.findViewById(R.id.stationtext)).setText(stationtext);
        ((TextView) view.findViewById(R.id.directiontext)).setText(directiontext);
        ((TextView) view.findViewById(R.id.messagetext)).setText(messagetext);
        ((TextView) view.findViewById(R.id.rowdebugtext)).setText(rowdebugtext);

        return view;
    }




}
