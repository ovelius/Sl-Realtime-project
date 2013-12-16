package se.poochoo.reminder;

import android.content.Context;
import android.util.Log;
import android.view.View;

import com.google.android.gms.location.LocationClient;

import java.util.Timer;
import java.util.TimerTask;

import se.poochoo.LocationHelper;
import se.poochoo.R;
import se.poochoo.net.NetworkInterface;
import se.poochoo.proto.Messages;

/**
 * Created by Erik on 2013-12-08.
 */
public class ReminderTask extends TimerTask {
    private static final int NO_DATA_ERROR_TIME = 100000;
    private static final int AUTO_CORRECTION_THRESHOLD = 80000;
    private final Context context;
    private final Messages.SmartListData listData;
    private Messages.ListItem.ProximityAssessment assessment =
            Messages.ListItem.ProximityAssessment.UNKNOWN;
    private long expireTime;
    private long lastSuccessFulLoadTime;
    private Timer timer;
    private boolean active = true;

    public ReminderTask(Context context,
                        Messages.SmartListData listData,
                        long loadTime,
                        int departsInSeconds) {
        this.lastSuccessFulLoadTime = loadTime;
        this.context = context;
        this.listData = listData;
        this.timer = new Timer();
        setExpireTime(departsInSeconds);
        if (listData.getDisplayItem().hasProximityAssessment()) {
          this.assessment = listData.getDisplayItem().getProximityAssessment();
        }
        timer.scheduleAtFixedRate(this,
                ReminderHelper.UPDATE_NOTIFICATION_INTERVAL,
                ReminderHelper.UPDATE_NOTIFICATION_INTERVAL);
    }

    private void setExpireTime(int departsInSeconds) {
        this.expireTime = System.currentTimeMillis() + (departsInSeconds * 1000);
    }

    public boolean isActive() {
        return active;
    }

    @Override
    public boolean cancel() {
        boolean superCancel = super.cancel();
        active = false;
        return superCancel;
    }

    private void trySingleLocationUpdate(Context context) {
        try {
            LocationHelper.createForSingleUpdate(context);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @Override
    public void run() {
        if (System.currentTimeMillis() >= expireTime ) {
            ReminderHelper.cancelNotification(context, listData.getSelector());
            timer.cancel();
            return;
        }
        trySingleLocationUpdate(context);
        Messages.SmartRequest.Builder requestBuilder = Messages.SmartRequest.newBuilder()
                .addExplicitSelector(listData.getSelector());
        LocationHelper.addLocationToRequestStatic(requestBuilder.getDeviceDataBuilder());
        Messages.SmartResponse response = null;
        try {
            response = NetworkInterface.provider.get(context, false)
                .sendRequestSynchronous(requestBuilder);
            lastSuccessFulLoadTime = System.currentTimeMillis();
        } catch (NetworkInterface.NetworkException exception) {
            exception.printStackTrace();
        }
        if (active) {
            Messages.SmartListData closeListData = null;
            int minDiff = Integer.MAX_VALUE;
            if (response != null) {
                long currentTime = System.currentTimeMillis();
                for (Messages.SmartListData listData : response.getListDataList()) {
                    long expectedTime = currentTime + (listData.getDisplayItem().getSecondsLeft() * 1000);
                    int diff = (int)(Math.abs(expireTime - expectedTime));
                    if (diff < minDiff) {
                        minDiff = Math.abs(diff);
                        closeListData = listData;
                    }
                }
            }

            if (closeListData != null && minDiff < AUTO_CORRECTION_THRESHOLD) {
                setExpireTime(closeListData.getDisplayItem().getSecondsLeft());
                boolean showActionMessage = false;
                if (closeListData.getDisplayItem().hasProximityAssessment()) {
                    showActionMessage = !assessment.equals(closeListData.getDisplayItem().getProximityAssessment());
                    assessment = closeListData.getDisplayItem().getProximityAssessment();
                }
                ReminderHelper.showNotificationFor(context, closeListData, lastSuccessFulLoadTime, showActionMessage);
            } else if ((System.currentTimeMillis() - lastSuccessFulLoadTime) >= NO_DATA_ERROR_TIME) {
                ReminderHelper.showErrorNotification(context, listData);
            }
        }
    }
}
