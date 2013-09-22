package se.poochoo;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.os.Bundle;
import android.widget.EditText;
import android.widget.Toast;

/**
 * Created by Theo on 2013-09-18.
 */
public class BetaActivity extends Activity {

    final Context context = this;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // The activity is being created.
        //setContentView(R.layout.dialog);

        AlertDialog.Builder alertDialogBuilder = new AlertDialog.Builder(
                context);
        final EditText wantBetaEditText = new EditText(this);
        final EditText gotBetaEditText = new EditText(this);


        alertDialogBuilder
                .setIcon(R.drawable.action_beta)
                .setTitle("Beta application feedback")
                .setMessage("Please describe your problem. We've attached the context of your app to this message.")
                .setView(wantBetaEditText)
                .setView(gotBetaEditText)
                .setCancelable(true)
                .setPositiveButton("Send", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface dialog, int id) {
                        // if this button is clicked,
                        //Take string from edittext and
                        //TODO: context
                        // do something with it
                        String stringWantBetaEditText = wantBetaEditText.getText().toString();
                        String stringGotBetaEditText = gotBetaEditText.getText().toString();
                        //Then
                        // close current activity
                        BetaActivity.this.finish();
                    }
                })
                .setNegativeButton("Cancel", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface dialog, int id) {
                        // if this button is clicked, just close
                        // the dialog box and do nothing
                        BetaActivity.this.finish();

                    }
                })
                .setOnCancelListener(new DialogInterface.OnCancelListener(){
                    public void onCancel(DialogInterface dialog){
                        BetaActivity.this.finish();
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