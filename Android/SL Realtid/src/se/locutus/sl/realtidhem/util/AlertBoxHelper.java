package se.locutus.sl.realtidhem.util;

import se.locutus.sl.realtidhem.R;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.Dialog;
import android.content.DialogInterface;
import android.content.SharedPreferences;
import android.preference.PreferenceManager;

public class AlertBoxHelper {
  public static Dialog displayOnTimeAlertBox(final Activity context, int title,
                                             int message) {
    return displayOnTimeAlertBox(context, title, message, null);
  }

  public static Dialog displayOnTimeAlertBox(final Activity context, int title,
                                             int message, final Runnable cont) {
    String key = title + "_" + message + "_" + context.getClass().getName();
    SharedPreferences settings = 
        PreferenceManager.getDefaultSharedPreferences(context);
    boolean show = settings.getBoolean(key, true);
    if(show) {
      SharedPreferences.Editor edit = settings.edit();
      edit.putBoolean(key, false);
      edit.commit();
      return displayAlertBox(context, title, message, cont);
    } else {
      if(cont != null) {
        context.runOnUiThread(cont);
      }
      return null;
    }
  }

  public static Dialog displayAlertBox(final Activity context,int title,
                                       int message) {
    return displayAlertBox(context, title, message, null);
  }

  public static Dialog displayAlertBox(final Activity context,int title,
                                       int message, final Runnable cont) {
    AlertDialog.Builder alertbox = new AlertDialog.Builder(context);
    alertbox.setMessage(message);
    if(title != 0 ) {
      alertbox.setTitle(title);
    }
    alertbox.setNeutralButton(context.getResources().getText(R.string.ok),
      new DialogInterface.OnClickListener() {
        @Override
        public void onClick(DialogInterface arg0, int arg1) {
          arg0.dismiss();
          if(cont != null)
            context.runOnUiThread(cont); 
        }
      });
    return alertbox.show();
  }
}
