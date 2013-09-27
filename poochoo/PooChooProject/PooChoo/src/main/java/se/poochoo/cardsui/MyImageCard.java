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

public class MyImageCard extends Card {

    public MyImageCard(String title, int image){
        super(title, image);
    }

    @Override
    public View getCardContent(Context context) {
        View view = LayoutInflater.from(context).inflate(R.layout.card_picture, null);

        //((TextView) view.findViewById(R.id.title)).setText(title);
        //((ImageView) view.findViewById(R.id.imageView1)).setImageResource(image);

        return view;
    }




}
