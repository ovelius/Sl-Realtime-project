package se.poochoo.widget;

import android.app.Service;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.location.Location;
import android.net.Uri;
import android.os.Bundle;
import android.os.IBinder;
import android.preference.PreferenceManager;
import android.util.Log;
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
import se.poochoo.proto.Messages;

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
    private static List<Messages.SmartListData> listItems = new ArrayList<Messages.SmartListData>();
    private long lastUpdate = 0;
    private boolean debug = false;
    private static boolean userTriggered = false;

    @Override
    public void onCreate() {
        super.onCreate();
        SharedPreferences sharedPrefs = PreferenceManager.getDefaultSharedPreferences(this);
        debug = sharedPrefs.getBoolean("preference_debug", false);
        locationClient = new LocationClient(this, this, this);
        locationClient.connect();
    }

    private int[] getAllWidgetIds(AppWidgetManager manager) {
        return manager.getAppWidgetIds(new ComponentName(this, SimpleWidgetProvider.class));
    }

    public void maybeClearList() {
        if (needsUpdate()) {
            listItems = new ArrayList<Messages.SmartListData>();
            AppWidgetManager manager = AppWidgetManager.getInstance(this);
            RemoteViews views = new RemoteViews(this.getPackageName(), R.layout.widget);
            for (int id : getAllWidgetIds(manager)) {
                views.setRemoteAdapter(R.id.widgetList, SimpleWidgetProvider.createRemoteListAdapterIntent(this, id));
                views.setViewVisibility(R.id.widgetUpdate, View.VISIBLE);
                manager.partiallyUpdateAppWidget(id, views);
            }
            clearingTimer.cancelTimer();
            stopSelf();
            Log.e(this.getClass().toString(), "Shutting down service due to stale data  :/");
        }
    }

    private boolean needsUpdate() {
        return System.currentTimeMillis() - lastUpdate > STALE_DATA_TIMEOUT;
    }

    private void ensureNetworkReady() {
        if (dataStore == null) {
            dataStore = new SelectionUserDataSource(this);
            dataStore.open();
        }
    }

    private void loadNewItems() {
        if (userTriggered) {
            Log.e(this.getClass().toString(), "Loading items on user request");
            ensureNetworkReady();
            Messages.SmartResponse response = NetworkInterface.provider.get(this, false)
                    .sendRequestSynchronous(buildRequest());
            // TODO: Handle null response
            lastUpdate = System.currentTimeMillis();
            listItems = response.getListDataList();
            this.userTriggered = false;
        } else if (listItems.size() > 0) {
            listItems = new ArrayList<Messages.SmartListData>();
            Log.e(this.getClass().toString(), "Clearing list because it's too old");
        }
    }

    private Messages.SelectionDeviceData.Position getPosition() {
        Location location = locationClient.isConnected() ?  locationClient.getLastLocation() : null;
        if (location == null) {
            return null;
        }
        return Messages.SelectionDeviceData.Position.newBuilder()
                .setLat(location.getLatitude())
                .setLng(location.getLongitude())
                .setAccuracy((int) location.getAccuracy())
                .build();
    }

    private Messages.SmartRequest.Builder buildRequest() {
        Messages.SelectionDeviceData.Position position = getPosition();
        Messages.SmartRequest.Builder builder = Messages.SmartRequest.newBuilder()
                .setUserSelection(dataStore.getAllStoredUserActions());
        if (debug) {
            builder.setDebug(debug);
        }
        if (position != null) {
            builder.setDeviceData(Messages.SelectionDeviceData.newBuilder().setPosition(position));
        }
        return builder;
    }

    public  List<Messages.SmartListData> getListData() {
        Log.e(this.getClass().toString(), "Getting list data, user triggered is " + userTriggered);
        if (needsUpdate()) {
            Log.e(this.getClass().toString(), "Need to update list");
            loadNewItems();
        }
        return listItems;
    }

    private void updateWidget(int id) {
        this.userTriggered = true;
        RemoteViews views = new RemoteViews(this.getPackageName(), R.layout.widget);
        AppWidgetManager manager = AppWidgetManager.getInstance(this);
        views.setViewVisibility(R.id.widgetUpdate, View.GONE);
        views.setViewVisibility(R.id.widgetLoading, View.VISIBLE);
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
            this.viewsFactory = new ViewsFactory(this);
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
            Log.e(this.getClass().toString(), "Cancel previous timer");
            clearingTimer.cancelTimer();
        }

        AppWidgetManager manager = AppWidgetManager.getInstance(this);
        RemoteViews views = new RemoteViews(this.getPackageName(), R.layout.widget);
        for (int id : getAllWidgetIds(manager)) {
            views.setViewVisibility(R.id.widgetLoading, View.GONE);
            manager.partiallyUpdateAppWidget(id, views);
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
