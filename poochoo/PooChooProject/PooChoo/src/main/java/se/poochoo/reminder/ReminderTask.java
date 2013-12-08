package se.poochoo.reminder;

import android.content.Context;
import android.util.Log;
import android.view.View;

import java.util.Timer;
import java.util.TimerTask;

import se.poochoo.R;
import se.poochoo.net.NetworkInterface;
import se.poochoo.proto.Messages;

/**
 * Created by Erik on 2013-12-08.
 */
public class ReminderTask extends TimerTask {
    private static final int AUTO_CORRECTION_THRESHOLD = 70000;
    private final Context context;
    private final Messages.DataSelector departure;
    private long expireTime;
    private Timer timer;

    public ReminderTask(Context context,
                        Messages.DataSelector departure,
                        int departsInSeconds) {
        this.context = context;
        this.departure = departure;
        this.timer = new Timer();
        setExpireTime(departsInSeconds);
        timer.scheduleAtFixedRate(this,
                ReminderHelper.UPDATE_NOTIFICATION_INTERVAL,
                ReminderHelper.UPDATE_NOTIFICATION_INTERVAL);
    }

    private void setExpireTime(int departsInSeconds) {
        this.expireTime = System.currentTimeMillis() + (departsInSeconds * 1000);
    }

    @Override
    public void run() {
        if (System.currentTimeMillis() >= expireTime ) {
            ReminderHelper.cancelNotification(context, departure);
            timer.cancel();
            return;
        }
        Messages.SmartRequest.Builder requestBuilder = Messages.SmartRequest.newBuilder()
                .addExplicitSelector(departure);
        Messages.SmartResponse response = NetworkInterface.provider.get(context, false)
                .sendRequestSynchronous(requestBuilder);

        long currentTime = System.currentTimeMillis();
        int minDiff = Integer.MAX_VALUE;
        Messages.SmartListData closeListData = null;
        for (Messages.SmartListData listData : response.getListDataList()) {
            long expectedTime = currentTime + (listData.getDisplayItem().getSecondsLeft() * 1000);
            int diff = (int)(Math.abs(expireTime - expectedTime));
            if (diff < minDiff) {
                minDiff = Math.abs(diff);
                closeListData = listData;
            }
        }

        if (closeListData != null) {
            if (minDiff < AUTO_CORRECTION_THRESHOLD) {
                setExpireTime(closeListData.getDisplayItem().getSecondsLeft());
            }
            ReminderHelper.showNotificationFor(context, closeListData);
        }
    }
}
