package se.poochoo.widget;

import android.app.Service;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Intent;
import android.location.Location;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.RemoteViews;
import android.widget.RemoteViewsService;
import android.widget.Toast;

import com.google.android.gms.common.ConnectionResult;
import com.google.android.gms.common.GooglePlayServicesClient;
import com.google.android.gms.location.LocationClient;

import java.util.ArrayList;
import java.util.List;

import se.poochoo.R;
import se.poochoo.db.SelectionUserDataSource;
import se.poochoo.net.NetworkInterface;
import se.poochoo.proto.Messages.SmartResponse;
import se.poochoo.proto.Messages.SmartRequest;
import se.poochoo.proto.Messages.SmartListData;
import se.poochoo.proto.Messages.ListItem;
import se.poochoo.proto.Messages.DataSelector;
import se.poochoo.proto.Messages.SelectionDeviceData;

/**
 * Created by Erik on 2013-09-29.
 */
public class WidgetService extends RemoteViewsService implements
        GooglePlayServicesClient.ConnectionCallbacks,
        GooglePlayServicesClient.OnConnectionFailedListener {

    private static final long STALE_DATA_TIMEOUT = 30*1000;
    private ViewsFactory viewsFactory;
    private SelectionUserDataSource dataStore;
    private LocationClient locationClient;
    private ClearingTimer clearingTimer;
    private static List<SmartListData> listItems = new ArrayList<SmartListData>();
    private static long lastUpdate = 0;

    private static boolean userTriggered = false;

    public static void userAction() {
        userTriggered = true;
    }

    public static boolean isUserTriggered() {
        return userTriggered;
    }

    @Override
    public void onCreate() {
        super.onCreate();
        locationClient = new LocationClient(this, this, this);
        locationClient.connect();
    }

    public boolean isPromoted(DataSelector selector) {
        return dataStore.isPromoted(selector);
    }

    private int[] getAllWidgetIds(AppWidgetManager manager) {
        return manager.getAppWidgetIds(new ComponentName(this, SimpleWidgetProvider.class));
    }

    public void maybeClearList() {
        if (needsUpdate()) {
            listItems = new ArrayList<SmartListData>();
            AppWidgetManager manager = AppWidgetManager.getInstance(this);
            RemoteViews views = new RemoteViews(this.getPackageName(), R.layout.widget);
            for (int id : getAllWidgetIds(manager)) {
                views.setRemoteAdapter(R.id.widgetList, SimpleWidgetProvider.createRemoteListAdapterIntent(this, id));
                views.setViewVisibility(R.id.widgetUpdate, View.VISIBLE);
                views.setViewVisibility(R.id.widgetLoading, View.GONE);
                manager.partiallyUpdateAppWidget(id, views);
            }
            clearingTimer.cancelTimer();
            stopSelf();
        }
    }

    private boolean needsUpdate() {
        return System.currentTimeMillis() - lastUpdate > STALE_DATA_TIMEOUT;
    }

    private void ensureDatabaseReady() {
        if (dataStore == null || dataStore.isClosed()) {
            dataStore = new SelectionUserDataSource(this);
            dataStore.open();
        }
    }

    private void loadNewItems() {
        NetworkInterface.NetworkException savedException = null;
        if (userTriggered) {
            ensureDatabaseReady();
            try {
                SmartResponse response = NetworkInterface.provider.get(this, false)
                        .sendRequestSynchronous(buildRequest());
                listItems = response.getListDataList();
            } catch (NetworkInterface.NetworkException exception) {
                savedException = exception;
            }
            lastUpdate = System.currentTimeMillis();
            this.userTriggered = false;
        } else if (listItems.size() > 0) {
            listItems = new ArrayList<SmartListData>();
        }
        AppWidgetManager manager = AppWidgetManager.getInstance(this);
        RemoteViews views = new RemoteViews(this.getPackageName(), R.layout.widget);
        for (int id : getAllWidgetIds(manager)) {
            views.setViewVisibility(R.id.widgetLoading, View.GONE);
            manager.partiallyUpdateAppWidget(id, views);
        }
        if (savedException != null) {
            throw savedException;
        }
    }

    private SelectionDeviceData.Position getPosition() {
        Location location = locationClient.isConnected() ?  locationClient.getLastLocation() : null;
        if (location == null) {
            return null;
        }
        return SelectionDeviceData.Position.newBuilder()
                .setLat(location.getLatitude())
                .setLng(location.getLongitude())
                .setAccuracy((int) location.getAccuracy())
                .build();
    }

    private SmartRequest.Builder buildRequest() {
        SelectionDeviceData.Position position = getPosition();
        SmartRequest.Builder builder = SmartRequest.newBuilder()
                .setUserSelection(dataStore.getAllStoredUserActions());
        if (position != null) {
            builder.setDeviceData(SelectionDeviceData.newBuilder().setPosition(position));
        }
        return builder;
    }

    public  List<SmartListData> getListData() {
        if (needsUpdate()) {
            loadNewItems();
        }
        return listItems;
    }

    private void updateWidget(int id) {
        this.userTriggered = true;
        RemoteViews views = new RemoteViews(this.getPackageName(), R.layout.widget);
        AppWidgetManager manager = AppWidgetManager.getInstance(this);
        if (needsUpdate()) {
          views.setViewVisibility(R.id.widgetUpdate, View.GONE);
          views.setViewVisibility(R.id.widgetLoading, View.VISIBLE);
        } else {
          views.setViewVisibility(R.id.widgetUpdate, View.GONE);
          views.setViewVisibility(R.id.widgetLoading, View.GONE);
        }
        manager.notifyAppWidgetViewDataChanged(id, R.id.widgetList);
        manager.partiallyUpdateAppWidget(id, views);
        setTimer();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && intent.hasExtra(AppWidgetManager.EXTRA_APPWIDGET_ID)) {
            updateWidget(intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID));
        }
        return Service.START_STICKY; // Maybe START_REDELIVER_INTENT instead.
    }

    @Override
    public RemoteViewsFactory onGetViewFactory(Intent intent) {
        if (viewsFactory == null) {
            this.viewsFactory = new ViewsFactory(this, locationClient);
        }
        return viewsFactory;
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        NetworkInterface.close();
        if (dataStore != null) {
          dataStore.close();
        }
    }

    private void setTimer() {
        if (clearingTimer != null) {
            clearingTimer.cancelTimer();
        }
        clearingTimer = new ClearingTimer(this, STALE_DATA_TIMEOUT);
    }

    @Override
    public void onConnected(Bundle bundle) {

    }

    @Override
    public void onDisconnected() {

    }

    @Override
    public void onConnectionFailed(ConnectionResult connectionResult) {

    }
}
