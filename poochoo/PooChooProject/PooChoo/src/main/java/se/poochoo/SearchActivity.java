package se.poochoo;

import android.app.Activity;
import android.content.Intent;
import android.content.IntentSender;
import android.content.SharedPreferences;
import android.location.Location;
import android.net.Uri;
import android.os.Bundle;
import android.preference.PreferenceManager;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.widget.AdapterView;
import android.widget.AdapterView.OnItemClickListener;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.Toast;

import com.google.android.gms.common.ConnectionResult;
import com.google.android.gms.common.GooglePlayServicesClient;
import com.google.android.gms.location.LocationClient;

import java.util.ArrayList;
import java.util.List;

import se.poochoo.db.SelectionUserDataSource;
import se.poochoo.net.NetworkInterface;
import se.poochoo.proto.Messages;
import se.poochoo.proto.Messages.DataSelector;
import se.poochoo.proto.Messages.SelectionUserData.SelectionType;
import se.poochoo.proto.Messages.ListItem;
import se.poochoo.proto.Messages.SelectionDeviceData;
import se.poochoo.proto.Messages.SmartResponse;
import se.poochoo.proto.Messages.SmartRequest;
import se.poochoo.proto.Messages.SmartListData;

import android.widget.SearchView;
import android.widget.Button;

/**
 * Created by Theo on 2013-09-18.
 */
public class SearchActivity extends Activity implements
        OnItemClickListener,
        AdapterView.OnItemLongClickListener,
        NetworkInterface.ResponseCallBack,
        GooglePlayServicesClient.ConnectionCallbacks,
        GooglePlayServicesClient.OnConnectionFailedListener {

    private ListView listView;
    private List<RowItem> rowItems;
    private List<Messages.SmartListData> listItems;
    private NetworkInterface network;
    private LocationClient locationClient;
    private SelectionUserDataSource dataStore;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // The activity is being created.
        setContentView(R.layout.activity_search);
        dataStore = new SelectionUserDataSource(this);
        dataStore.open();
        network = new NetworkInterface(this);
        locationClient = new LocationClient(this, this, this);
    }

    private Messages.SelectionDeviceData.Position getPosition() {
        Location location = locationClient.isConnected() ?  locationClient.getLastLocation() : null;
        if (location == null) {
            return null;
        }
        long now = System.currentTimeMillis();
        long locationAgeSeconds = (now - location.getTime()) / 1000;
        showToast("Using location from " + locationAgeSeconds);
        return Messages.SelectionDeviceData.Position.newBuilder()
                .setLat(location.getLatitude())
                .setLng(location.getLongitude())
                .setAccuracy((int) location.getAccuracy())
                .build();
    }

    private Messages.SmartRequest.Builder buildRequest() {
        Messages.SelectionDeviceData.Position position = getPosition();
        Messages.SelectionDeviceData deviceData = position == null ?
                Messages.SelectionDeviceData.newBuilder().build() :
                Messages.SelectionDeviceData.newBuilder().setPosition(position)
                .build();
        return Messages.SmartRequest.newBuilder()
                .setDebug(true)
                .addAllUserSelection(dataStore.getAllStoredUserActions())
                .setDeviceData(deviceData);
    }

    private void loadDataFromServer(Messages.SmartRequest.Builder request) {
        LinearLayout dataLoadProgress = (LinearLayout) findViewById(R.id.dataLoadProgress);
        dataLoadProgress.setVisibility(View.VISIBLE);
        network.sendRequest(request, 20000, this);
    }

    @Override
    public void onStart() {
        super.onStart();
        locationClient.connect();
    }

    @Override
    public void onItemClick(AdapterView<?> parent, View view, int position,
                            long id) {
        Intent dialogintent = new Intent(this, DialogActivity.class);
        // TODO: Theo: Break out to shared constant.
        dialogintent.putExtra("listItem", this.listItems.get(position).toByteArray());
        startActivity(dialogintent);
    }

    @Override
    public boolean onItemLongClick(AdapterView<?> parent, View view, int position, long id) {
        showToast("Swype that shit");
        return false;
    }

    @Override
    public boolean onCreateOptionsMenu(Menu searchmenu) {
        MenuInflater inflater = getMenuInflater();
        inflater.inflate(R.menu.search, searchmenu);
        MenuItem searchViewItem = searchmenu.findItem(R.id.action_search);
        SearchView searchView = (SearchView) searchViewItem.getActionView();
        searchView.setQueryHint("Station name?");
        searchView.setIconifiedByDefault(false);
        searchView.requestFocus();
        final SearchView.OnQueryTextListener queryTextListener = new SearchView.OnQueryTextListener() {
            @Override
            public boolean onQueryTextChange(String newText) {
                if (newText.length() > 1) {
                    Messages.SmartRequest.Builder request = buildRequest();
                    request.setSearchQuery(Messages.SearchQuery.newBuilder().setQuery(newText));
                    loadDataFromServer(request);
                } else {
                    clearList();
                }
                return true;
            }

            @Override
            public boolean onQueryTextSubmit(String query) {
                if (query.length() > 1) {
                    Messages.SmartRequest.Builder request = buildRequest();
                    request.setSearchQuery(Messages.SearchQuery.newBuilder().setQuery(query));
                    loadDataFromServer(request);
                } else {
                    clearList();
                }
                return true;
            }
        };

        searchView.setOnQueryTextListener(queryTextListener);
        return true;
    }

    @Override
    public void handleResponse(final Messages.SmartResponse response, final NetworkInterface.Status status) {
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                if (status == NetworkInterface.Status.SUCCESS) {
                    processServerResponse(response);
                } else {
                    showToast("Response status != Success");
                }
                LinearLayout dataLoadProgress = (LinearLayout) findViewById(R.id.dataLoadProgress);
                dataLoadProgress.setVisibility(View.GONE);
            }
        });
    }

    private void processServerResponse(Messages.SmartResponse response) {
        rowItems = new ArrayList<RowItem>();
        for (Messages.SmartListData listDataItem :  response.getListDataList()) {
            listDataItem.getSelector();
            Messages.ListItem item = listDataItem.getDisplayItem();
            RowItem row = RowItem.fromListItemProto(item);
            rowItems.add(row);
        }
        listItems = response.getListDataList();
        listView = (ListView) findViewById(R.id.list);
        CustomBaseAdapter adapter = new CustomBaseAdapter(this, rowItems);
        listView.setAdapter(adapter);
        showToast("Loaded " + response.getListDataCount() + " items from server");
    }

    private void clearList() {
        listView = (ListView) findViewById(R.id.list);
        rowItems = new ArrayList<RowItem>();
        CustomBaseAdapter adapter = new CustomBaseAdapter(this, rowItems);
        listView.setAdapter(adapter);
    }

    @Override
    public void onConnected(Bundle bundle) {
        showToast("Location is here :)");
    }

    @Override
    public void onDisconnected() {
        showToast("Location disconnected :( ");
    }

    @Override
    public void onConnectionFailed(ConnectionResult connectionResult) {
        showToast("Location failed :( Emulator?");
    }

    private void showToast(final String message) {
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                Toast.makeText(
                        SearchActivity.this, message, Toast.LENGTH_SHORT)
                        .show();
            }
        });
    }

}
