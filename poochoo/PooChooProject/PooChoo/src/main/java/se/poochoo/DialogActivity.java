package se.poochoo;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import android.view.LayoutInflater;

import com.google.protobuf.InvalidProtocolBufferException;

import se.poochoo.db.SelectionUserDataSource;
import se.poochoo.proto.Messages;
import se.poochoo.proto.Messages.DataSelector;
/**
 * Created by Theo on 2013-09-18.
 */
public class DialogActivity extends Activity {

    private SelectionUserDataSource selectedData;
    private Messages.SmartListData listData;
    private DataSelector selector;

    final Context context = this;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        //setContentView(R.layout.dialog);
        Intent dialogintent = getIntent();
        try {
            listData = Messages.SmartListData.parseFrom(dialogintent.getByteArrayExtra("listItem"));
        } catch (InvalidProtocolBufferException e) {
            e.printStackTrace();
            throw new RuntimeException(e);
        }
        selector = listData.getSelector();
        Messages.ListItem listItem = listData.getDisplayItem();

//TODO: Theo: Fix the small activity visible on the sides of the dialog :@
        selectedData = new SelectionUserDataSource(DialogActivity.this);
        selectedData.open();

        LayoutInflater departureDialogTitleInflater = this.getLayoutInflater();
        final View dialog_title = departureDialogTitleInflater.inflate(R.layout.departure_dialog_header, null);
        CheckBox starDepartureCheckBox = (CheckBox) dialog_title.findViewById(R.id.starDepartureCheckBox);
        ImageView departureDialogHeaderTypeImageView = (ImageView) dialog_title.findViewById(R.id.departureDialogHeaderTypeImageView);
        TextView departureDialogHeaderTextView = (TextView) dialog_title.findViewById(R.id.departureDialogHeaderTextView);
        //starDepartureCheckBox.setOnCheckedChangeListener(new ...);

        departureDialogHeaderTextView.setText(listItem.getStopName() + " for " + listItem.getDepartureName());

        int departureType;
        switch (listItem.getTrafficType()){
            case BUS:
                departureType = R.drawable.icon_traffic_bus;
                break;
            case METRO:
                departureType = R.drawable.icon_traffic_subway;
                break;
            case TRAIN:
                departureType = R.drawable.icon_traffic_train;
                break;
            case TRAM:
                departureType = R.drawable.icon_traffic_tram;
                break;
            default:
                departureType = R.drawable.icon_traffic_unknown;
        }
        departureDialogHeaderTypeImageView.setImageResource(departureType);

        final AlertDialog.Builder departureDialogBuilder = new AlertDialog.Builder(context);
        LayoutInflater departureDialogInflater = this.getLayoutInflater();
        final View view = departureDialogInflater.inflate(R.layout.dialog, null);

        ((TextView)view.findViewById(R.id.dialogTimeTextFirst)).setText(listItem.getDepartureTime());
        //TODO: Implement text share intent of departure
        final ImageButton shareDepartureFirst = (ImageButton)view.findViewById(R.id.shareDepartureFirst);
        ((TextView)view.findViewById(R.id.dialogMessageTextFirst)).setText("Message from listitem...");
        ((TextView)view.findViewById(R.id.dialogDebugTextFirst)).setText(listItem.getScore().toString());

        final TextView dialogTimeTextSecond = (TextView)view.findViewById(R.id.dialogTimeTextSecond);
        final ImageButton shareDepartureSecond = (ImageButton)view.findViewById(R.id.shareDepartureSecond);
        final TextView dialogMessageTextSecond = (TextView)view.findViewById(R.id.dialogMessageTextSecond);
        final TextView dialogDebugTextSecond = (TextView)view.findViewById(R.id.dialogDebugTextSecond);

        final TextView dialogTimeTextThird = (TextView)view.findViewById(R.id.dialogTimeTextThird);
        final ImageButton shareDepartureThird = (ImageButton)view.findViewById(R.id.shareDepartureThird);
        final TextView dialogMessageTextThird = (TextView)view.findViewById(R.id.dialogMessageTextThird);
        final TextView dialogDebugTextThird = (TextView)view.findViewById(R.id.dialogDebugTextThird);

        departureDialogBuilder
                .setIcon(R.drawable.action_beta)
                .setCustomTitle(dialog_title)
                .setView(view)
                .setCancelable(true)
                .setPositiveButton(R.string.departureDialogButtonRight, new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface dialog, int id) {
                        DialogActivity.this.finish();
                    }
                })
                .setNeutralButton(R.string.departureDialogButtonMiddle, new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface dialog, int id) {
                        DialogActivity.this.finish();
                    }
                })
                .setNegativeButton(R.string.departureDialogButtonLeft, new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface dialog, int id) {
                        DialogActivity.this.finish();
                    }
                })
                .setOnCancelListener(new DialogInterface.OnCancelListener(){
                public void onCancel(DialogInterface dialog){
                    DialogActivity.this.finish();
                }
                });

        AlertDialog alertDialog = departureDialogBuilder.create();
        alertDialog.show();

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
