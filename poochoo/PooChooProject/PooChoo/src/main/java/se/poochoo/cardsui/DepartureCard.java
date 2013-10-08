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
import se.poochoo.RowItem;
import se.poochoo.proto.Messages;

public class DepartureCard extends Card implements View.OnClickListener {

    public static interface OnCardClickListener {
        public void onClick(DepartureCard card);
    }

    public static DepartureCard fromSmartListDataProto(Messages.SmartListData listData) {
        Messages.ListItem listItem = listData.getDisplayItem();
        return new DepartureCard(
                listData,
                RowItem.TRAFFIC_TYPE_TO_ICON.get(listItem.getTrafficType()),
                listItem.getDepartureTime(),
                listItem.getStopName(),
                listItem.getDepartureName(),
                null,
                listItem.hasScore() ? listItem.getScore().toString() : null);
    }

    private final Messages.SmartListData smartListData;
    private OnCardClickListener listener;
    private float swipeSensitivity = 1.0f;
    private int indexInStack;

    private DepartureCard(Messages.SmartListData smartListData, int typeimage, String timetext, String stationtext, String directiontext, String messagetext, String rowdebugtext){
        super(typeimage, timetext, stationtext, directiontext, messagetext, rowdebugtext);
        this.smartListData = smartListData;
        this.setOnClickListener(this);
   }

    @Override
    public View getCardContent(Context context) {
        View view = LayoutInflater.from(context).inflate(R.layout.card_departure, null);

        ((ImageView) view.findViewById(R.id.typeimage)).setImageResource(typeimage);
        ((TextView) view.findViewById(R.id.timetext)).setText(timetext);
        ((TextView) view.findViewById(R.id.stationtext)).setText(stationtext);
        ((TextView) view.findViewById(R.id.directiontext)).setText(directiontext);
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
        if (!isSwipeable()) {
            view.findViewById(R.id.stardeparture).setVisibility(View.VISIBLE);
        } else {
            view.findViewById(R.id.stardeparture).setVisibility(View.GONE);
        }
        return view;
    }

    @Override
    public void onClick(View view) {
        if (listener != null) {
            listener.onClick(this);
        }
    }

    public Messages.DataSelector getSelector() {
        return smartListData.getSelector();
    }

    public Messages.SmartListData getListData() {
        return smartListData;
    }


    public Messages.SmartListData getSmartListData() {
        return smartListData;
    }

    public OnCardClickListener getListener() {
        return listener;
    }

    public void setListener(OnCardClickListener listener) {
        this.listener = listener;
    }

    @Override
    public float getSwipeSensitivity() {
        return swipeSensitivity;
    }

    public void setSwipeSensitivity(float swipeSensitivity) {
        this.swipeSensitivity = swipeSensitivity;
    }

    public int getIndexInStack() {
        return indexInStack;
    }

    public void setIndexInStack(int indexInStack) {
        this.indexInStack = indexInStack;
    }
}
