package se.poochoo;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;

import se.poochoo.net.NetworkInterface;
import se.poochoo.proto.Messages;

/**
 * Created by Erik on 2013-10-01.
 */
public class DialogHelper {

    public static boolean showFeedbackDialog(Activity context) {
        final NetworkInterface network =  NetworkInterface.provider.get(context, true);
        if (!network.canSendFeedback()) {
            return false;
        }

        final AlertDialog.Builder betaDialogBuilder = new AlertDialog.Builder(context);
        LayoutInflater betaDialogInflater = context.getLayoutInflater();
        final View view = betaDialogInflater.inflate(R.layout.dialog_beta, null);
        final EditText gotText = (EditText)view.findViewById(R.id.betaDialogEditTextGot);
        final EditText wantedText = (EditText)view.findViewById(R.id.betaDialogEditTextWanted);

        betaDialogBuilder
                .setIcon(R.drawable.action_beta)
                .setTitle(R.string.betaDialogTitle)
                .setView(view)
                .setCancelable(true)
                .setPositiveButton(R.string.betaDialogButtonRight, new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface dialog, int id) {
                        String gotString = gotText.getText().toString();
                        String wantedString = wantedText.getText().toString();
                        network.sendUserFeedbackRequest(Messages.UserFeedbackData.newBuilder().setMessage(gotString + wantedString).build());
                    }
                })
                .setNegativeButton(R.string.betaDialogButtonLeft, new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface dialog, int id) {
                    }
                });

        AlertDialog alertDialog = betaDialogBuilder.create();
        alertDialog.show();
        return true;
    }

}
