package se.poochoo.cardsui;

/**
 * Created by Theo on 2013-09-27.
 */
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import com.fima.cardsui.objects.Card;

import se.poochoo.R;
import se.poochoo.RowItem;
import se.poochoo.proto.Messages;

public class TaxiCard extends Card implements View.OnClickListener {




    @Override
    public View getCardContent(Context context) {
        View view = LayoutInflater.from(context).inflate(R.layout.card_departure, null);

        ((ImageView) view.findViewById(R.id.typeimage)).setImageResource(R.drawable.icon_traffic_taxi);
        ((TextView) view.findViewById(R.id.timetext)).setText("Order a cab from");
        ((TextView) view.findViewById(R.id.stationtext)).setText("Taxi Stockholm");
        ((TextView) view.findViewById(R.id.directiontext)).setText("");
        if(messagetext == null){
            ((TextView) view.findViewById(R.id.messagetext)).setVisibility(View.GONE);
        } else {
            ((TextView) view.findViewById(R.id.messagetext)).setText(messagetext);
        }
        if(rowdebugtext == null){
            ((TextView) view.findViewById(R.id.rowdebugtext)).setVisibility(View.GONE);
        } else {
            ((TextView) view.findViewById(R.id.rowdebugtext)).setText(rowdebugtext);
        }

        return view;
    }

    @Override
    public void onClick(View view) {

    }

}
