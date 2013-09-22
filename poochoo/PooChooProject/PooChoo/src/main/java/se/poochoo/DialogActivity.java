package se.poochoo;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.Dialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.Window;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import com.google.protobuf.InvalidProtocolBufferException;

import se.poochoo.db.SelectionUserDataSource;
import se.poochoo.proto.Messages;
import se.poochoo.proto.Messages.DataSelector;
import se.poochoo.proto.Messages.SelectionUserData.SelectionType;

import static android.app.PendingIntent.getActivity;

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
        // The activity is being created.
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

        // String stationTexts = dialogintent.getStringExtra("stationTexts");
     //   String directionTexts = dialogintent.getStringExtra("directionTexts");
       // String timeTexts = dialogintent.getStringExtra("timeTexts");
      //  String messageTexts = dialogintent.getStringExtra("messageTexts");
       // String rowDebugTexts = dialogintent.getStringExtra("rowDebugTexts");
        Integer typeImages = dialogintent.getIntExtra("typeImages",0);
//TODO: Theo: Fix the small activity visible on the sides of the dialog :@
        selectedData = new SelectionUserDataSource(DialogActivity.this);
        selectedData.open();
        AlertDialog.Builder alertDialogBuilder = new AlertDialog.Builder(
                context);

        // set title
        alertDialogBuilder.setTitle(listItem.getStopName() + " for " + listItem.getDepartureName());

        // set dialog message
        alertDialogBuilder
                .setIcon(typeImages)
                .setMessage(listItem.getDepartureTime() + "\t" + "messageTexts" + "\n" + "timeTexts" + "\t" + "messageTexts" + "\n"  + "timeTexts" + "\t" + "messageTexts" + "\n" + listItem.getScore().toString())
                .setCancelable(true)
                .setPositiveButton("OK",new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface dialog,int id) {
                        // if this button is clicked, close
                        // current activity
                        DialogActivity.this.finish();
                    }
                })
                .setNeutralButton("Promote(Share)",new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface dialog,int id) {
                        // if this button is clicked, just close
                        // the dialog box and do nothing

                        selectedData.storeAction(selector,
                                SelectionType.PROMOTE);
                        Toast.makeText(DialogActivity.this, "Promoted", Toast.LENGTH_SHORT)
                                .show();
                        DialogActivity.this.finish();
                    }
                })
                .setNegativeButton("Demote(Go2app)", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface dialog, int id) {
                        // if this button is clicked, just close
                        // the dialog box and do nothing

                        selectedData.storeAction(selector,
                                SelectionType.SUPPRESS);
                        Toast.makeText(DialogActivity.this, "Demoted", Toast.LENGTH_SHORT)
                                .show();
                        DialogActivity.this.finish();
                    }
                })
                .setOnCancelListener(new DialogInterface.OnCancelListener(){
                    public void onCancel(DialogInterface dialog){
                        DialogActivity.this.finish();
                    }
                });

        // create alert dialog
        AlertDialog alertDialog = alertDialogBuilder.create();

        // show it
        alertDialog.show();

/*
        // custom dialog
        final Dialog dialog = new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setContentView(R.layout.dialog);

        // set the custom dialog components - text, image and button
        TextView dialogStationText = (TextView) dialog.findViewById(R.id.dialogStationText);
        TextView dialogDirectionText = (TextView) dialog.findViewById(R.id.dialogDirectionText);
        TextView dialogTimeText = (TextView) dialog.findViewById(R.id.dialogTimeText);
        TextView dialogMessageText = (TextView) dialog.findViewById(R.id.dialogMessageText);
        ImageView dialogTypeImage = (ImageView) dialog.findViewById(R.id.dialogTypeImage);

        dialogStationText.setText(stationTexts);

        dialogDirectionText.setText(directionTexts);

        dialogTimeText.setText(timeTexts);

        dialogMessageText.setText(messageTexts);

        dialogTypeImage.setImageResource(R.drawable.subway_icon);

        .setPositiveButton("hej", new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface dialog, int id) {

                dialog.dismiss();
                finish();
            }
        });

        dialog.show();
*/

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
