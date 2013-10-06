package se.poochoo;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.SharedPreferences;
import android.preference.PreferenceManager;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;
import android.widget.Toast;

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

    /**
     * Shows a toast at most one time for the user.
     * Example: showOneTimeToast(this, R.string.onetimehelpmessage, Toast.DURATION_LONG);
     * @param activity the activity showing the toast
     * @param stringResource what string resource to show
     * @param duration a toast duration.
     */
    public static void showOneTimeToast(Activity activity, int stringResource, int duration) {
        showToastWithCount(activity, stringResource, duration, 1);
    }

    public static void showToastWithCount(final Activity activity, final int stringResource, final int duration, int count) {
        String key = "toast_" + String.valueOf(stringResource);
        SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(activity);
        int showCount = preferences.getInt(key, 0);
        if (showCount < count) {
            showCount++;
            SharedPreferences.Editor edit = preferences.edit();
            edit.putInt(key, showCount);
            edit.commit();
            activity.runOnUiThread( new Runnable() {
                @Override
                public void run() {
                    Toast.makeText(activity, stringResource, duration).show();
                }
            });
        }
    }
}
