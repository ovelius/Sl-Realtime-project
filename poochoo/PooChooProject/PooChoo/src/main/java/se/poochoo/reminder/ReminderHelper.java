package se.poochoo.reminder;

import android.app.Notification;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.media.RingtoneManager;
import android.net.Uri;

import com.google.android.gms.internal.di;

import java.util.HashMap;
import java.util.Map;
import java.util.Timer;

import se.poochoo.DialogActivity;
import se.poochoo.R;
import se.poochoo.cardsui.CardTicker;
import se.poochoo.proto.Messages;

/**
 * Created by Erik on 2013-12-08.
 */
public class ReminderHelper extends BroadcastReceiver {

    public static final Map<Messages.ListItem.ProximityAssessment, Integer> PROXIMITY_MESSAGES =
            new HashMap<Messages.ListItem.ProximityAssessment, Integer>();
    static {
        PROXIMITY_MESSAGES.put(Messages.ListItem.ProximityAssessment.IMPOSSIBLE, R.string.proximityImpossible);
        PROXIMITY_MESSAGES.put(Messages.ListItem.ProximityAssessment.MOVE_YOUR_ASS, R.string.proximityTimeToLeave);
        PROXIMITY_MESSAGES.put(Messages.ListItem.ProximityAssessment.RUN_FOR_IT, R.string.proximityRunForIt);
        PROXIMITY_MESSAGES.put(Messages.ListItem.ProximityAssessment.STAY_PUT, R.string.proximityRelax);
    }

    private static final String INTENT_EXTRA_SELECTOR_ID = "SelectorId";
    private static final Map<Integer, ReminderTask> tasks = new HashMap<Integer, ReminderTask>();
    static final long UPDATE_NOTIFICATION_INTERVAL = 30000;

    public static boolean hasActiveNotification(Messages.DataSelector selector) {
        ReminderTask task = tasks.get(selector.hashCode());
        if (task != null) {
            return task.isActive();
        }
        return false;
    }

    static String buildTitle(Context context, Messages.ListItem listItem, long loadTime) {
        int loadTimeDiffSeconds = (int)((System.currentTimeMillis() - loadTime) / 1000);
        int secondsLeft = listItem.getSecondsLeft() - loadTimeDiffSeconds;
        String departureTime = buildTickedDepartureTime(
                context, listItem.getDepartureTime(), secondsLeft);
        return departureTime + " " + listItem.getDepartureName();
    }

    static String buildErrorTitle(Messages.ListItem listItem) {
        return "?? " + listItem.getDepartureName();
    }

    static String buildTextContent(Context context, Messages.ListItem listItem) {
        if (listItem.hasProximityAssessment()) {
            Integer actionMessage = PROXIMITY_MESSAGES.get(listItem.getProximityAssessment());
            if (actionMessage != null) {
                return listItem.getStopName() + " - " + context.getString(actionMessage);
            }
        }
        return listItem.getStopName();
    }

    static String buildTickedDepartureTime(Context context, String currentDepartureText, int secondsLeft) {
        if (secondsLeft <= CardTicker.SECONDS_DEPARTED) {
            return context.getString(R.string.tickerDepartured);
        } else if (secondsLeft <= CardTicker.SECONDS_ABOUT_TO_DEPART) {
            return context.getString(R.string.tickerAboutToDepart);
        } else if (currentDepartureText.contains(" ")) {
            int newMinutes = secondsLeft / 60;
            String newDepartureTime = currentDepartureText.substring(currentDepartureText.indexOf(" "));
            return newMinutes + newDepartureTime;
        }
        return currentDepartureText;
    }

    public static void scheduleReminderFor(
            Context context,
            Messages.SmartListData listDataItem,
            int departsInSeconds,
            long loadTime) {
        showNotificationFor(context, listDataItem, loadTime, false);
        ReminderTask current = tasks.get(listDataItem.getSelector().hashCode());
        if (current != null && current.isActive()) {
            current.cancel();
            cancelNotification(context, listDataItem.getSelector());
        }
        tasks.put(listDataItem.getSelector().hashCode(),
                new ReminderTask(context, listDataItem, loadTime, departsInSeconds));
    }

    static void showErrorNotification(Context context, Messages.SmartListData listDataItem) {
        Messages.ListItem displayItem = listDataItem.getDisplayItem();
        String title = buildErrorTitle(listDataItem.getDisplayItem());
        String textContent = buildTextContent(context, displayItem);

        NotificationManager mNotificationManager = (NotificationManager)context.getSystemService(
                Context.NOTIFICATION_SERVICE);
        Intent intent = new Intent(context, DialogActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP);
        intent.putExtra(DialogActivity.SMART_LIST_DATA_EXTRA, listDataItem.toByteArray());

        PendingIntent contentIntent = PendingIntent.getActivity(
                context, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT | Notification.FLAG_ONGOING_EVENT);
        Notification not = new Notification.Builder(context)
                .setSmallIcon(R.drawable.icon_error_server)
                .setContentTitle(title)
                .setDeleteIntent(cancelIntent(context, listDataItem.getSelector()))
                .setContentIntent(contentIntent)
                .setTicker(context.getText(R.string.errorTextTimeout))
                .setContentText(textContent)
                .getNotification();
        mNotificationManager.notify(listDataItem.getSelector().hashCode(), not);
    }

    static PendingIntent cancelIntent(Context context, Messages.DataSelector selector) {
        Intent intent = new Intent(context , ReminderHelper.class);
        intent.putExtra(INTENT_EXTRA_SELECTOR_ID, selector.hashCode());
        return PendingIntent.getBroadcast(context, 0, intent, PendingIntent.FLAG_CANCEL_CURRENT);
    }

    static void showNotificationFor(
            Context context, Messages.SmartListData listDataItem, long loadTime,
            boolean showActionMessage) {
        Messages.ListItem displayItem = listDataItem.getDisplayItem();
        String title = buildTitle(context, displayItem, loadTime);
        String textContent = buildTextContent(context, displayItem);

        NotificationManager mNotificationManager = (NotificationManager)context.getSystemService(
                Context.NOTIFICATION_SERVICE);
        Intent intent = new Intent(context, DialogActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP);
        intent.putExtra(DialogActivity.SMART_LIST_DATA_EXTRA, listDataItem.toByteArray());

        int icon = displayItem.getRealtime() ? R.drawable.icon_realtime_on : R.drawable.icon_realtime_off;

        PendingIntent contentIntent = PendingIntent.getActivity(
                context, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT | Notification.FLAG_ONGOING_EVENT);
        Notification.Builder not = new Notification.Builder(context)
                .setSmallIcon(icon)
                .setContentTitle(title)
                .setDeleteIntent(cancelIntent(context, listDataItem.getSelector()))
                .setContentIntent(contentIntent)
                .setContentText(textContent);
        if (showActionMessage && displayItem.hasProximityAssessment()) {
            Integer actionMessage = PROXIMITY_MESSAGES.get(listDataItem.getDisplayItem().getProximityAssessment());
            if (actionMessage != null) {
                not.setTicker(context.getText(actionMessage));
                if (displayItem.getProximityAssessment() == Messages.ListItem.ProximityAssessment.MOVE_YOUR_ASS) {
                    Uri alarmSound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);
                    not.setSound(alarmSound);
                }
            }
        }
        mNotificationManager.notify(listDataItem.getSelector().hashCode(), not.getNotification());
    }

    static void cancelNotification(Context context, Messages.DataSelector dataSelector) {
        NotificationManager mNotificationManager = (NotificationManager)context.getSystemService(
                Context.NOTIFICATION_SERVICE);
        mNotificationManager.cancel(dataSelector.hashCode());
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        int selectorId = intent.getIntExtra(INTENT_EXTRA_SELECTOR_ID, 0);
        ReminderTask task = tasks.get(selectorId);
        if (task != null) {
            task.cancel();
        }
    }
}
