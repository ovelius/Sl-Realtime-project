package se.poochoo.reminder;

import android.app.Notification;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;

import com.google.android.gms.internal.di;

import java.util.Timer;

import se.poochoo.DialogActivity;
import se.poochoo.R;
import se.poochoo.proto.Messages;

/**
 * Created by Erik on 2013-12-08.
 */
public class ReminderHelper {

    static final long UPDATE_NOTIFICATION_INTERVAL = 30000;

    static String buildTitle(Messages.ListItem listItem) {
        return listItem.getDepartureTime() + " " + listItem.getDepartureName();
    }

    static String buildTextContent(Messages.ListItem listItem) {
        return listItem.getStopName();
    }

    public static void scheduleReminderFor(
            Context context,
            Messages.SmartListData listDataItem,
            int departsInSeconds) {
        showNotificationFor(context, listDataItem);
        new ReminderTask(context, listDataItem.getSelector(), departsInSeconds);
    }

    static void showNotificationFor(Context context, Messages.SmartListData listDataItem) {
        Messages.ListItem displayItem = listDataItem.getDisplayItem();
        String title = buildTitle(displayItem);
        String textContent = buildTextContent(displayItem);

        NotificationManager mNotificationManager = (NotificationManager)context.getSystemService(
                Context.NOTIFICATION_SERVICE);
        Intent intent = new Intent(context, DialogActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP);
        intent.putExtra(DialogActivity.SMART_LIST_DATA_EXTRA, listDataItem.toByteArray());

        int icon = displayItem.getRealtime() ? R.drawable.icon_realtime_on : R.drawable.icon_realtime_off;

        PendingIntent contentIntent = PendingIntent.getActivity(
                context, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT | Notification.FLAG_ONGOING_EVENT);
        Notification not = new Notification.Builder(context)
                .setSmallIcon(icon)
                .setContentTitle(title)
                .setContentIntent(contentIntent)
                .setContentText(textContent)
                .getNotification();
        mNotificationManager.notify(listDataItem.getSelector().hashCode(), not);
    }

    static void cancelNotification(Context context, Messages.DataSelector dataSelector) {
        NotificationManager mNotificationManager = (NotificationManager)context.getSystemService(
                Context.NOTIFICATION_SERVICE);
        mNotificationManager.cancel(dataSelector.hashCode());
    }
}
