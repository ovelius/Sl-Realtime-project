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
    private Messages.ListItem.ProximityAssessment assessment = null;
    private long expireTime;
    private long lastSuccessFulLoadTime;
    private Timer timer;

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
        } else {
          this.assessment = Messages.ListItem.ProximityAssessment.UNKNOWN;
        }
        timer.scheduleAtFixedRate(this,
                ReminderHelper.UPDATE_NOTIFICATION_INTERVAL,
                ReminderHelper.UPDATE_NOTIFICATION_INTERVAL);
    }

    private void setExpireTime(int departsInSeconds) {
        this.expireTime = System.currentTimeMillis() + (departsInSeconds * 1000);
    }

    private void requestLocationUpdate(Context context) {
        LocationHelper helper = new LocationHelper();
        LocationClient client = new LocationClient(context, helper, helper);
        helper.setLocationClient(client);
        client.connect();
    }

    @Override
    public void run() {
        if (System.currentTimeMillis() >= expireTime ) {
            ReminderHelper.cancelNotification(context, listData.getSelector());
            timer.cancel();
            return;
        }
        requestLocationUpdate(context);
        Messages.SmartRequest.Builder requestBuilder = Messages.SmartRequest.newBuilder()
                .addExplicitSelector(listData.getSelector());
        LocationHelper.addLocationsToRequest(null, requestBuilder.getDeviceDataBuilder());
        Messages.SmartResponse response = null;
        try {
            response = NetworkInterface.provider.get(context, false)
                .sendRequestSynchronous(requestBuilder);
            lastSuccessFulLoadTime = System.currentTimeMillis();
        } catch (NetworkInterface.NetworkException exception) {
            Log.e(getClass().toString(), exception.toString());
        }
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
        } else if ((System.currentTimeMillis() - lastSuccessFulLoadTime)  >= NO_DATA_ERROR_TIME) {
            ReminderHelper.showErrorNotification(context, listData);
        }
    }
}
