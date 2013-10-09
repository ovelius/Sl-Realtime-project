package se.poochoo;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.location.Location;
import android.os.Bundle;
import android.preference.PreferenceManager;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.Toast;

import com.fima.cardsui.objects.Card;
import com.fima.cardsui.views.CardUI;
import com.google.android.gms.common.ConnectionResult;
import com.google.android.gms.common.GooglePlayServicesClient;
import com.google.android.gms.location.LocationClient;

import java.util.List;

import se.poochoo.cardsui.CardHelper;
import se.poochoo.cardsui.CardStackBuilder;
import se.poochoo.cardsui.DepartureCard;
import se.poochoo.cardsui.TaxiCard;
import se.poochoo.db.SelectionUserDataSource;
import se.poochoo.net.NetworkInterface;
import se.poochoo.proto.Messages;

import android.widget.SearchView;

/**
 * Created by Theo on 2013-09-18.
 */
public class SearchActivity extends Activity implements
        GooglePlayServicesClient.ConnectionCallbacks,
        GooglePlayServicesClient.OnConnectionFailedListener {

    private List<Messages.SmartListData> listItems;
    private CardHelper cardHelper;
    private LocationClient locationClient;
    private SelectionUserDataSource dataStore;
    private boolean debugSetting;
    private CardUI mCardView;

    boolean hadExtras = false;
    String redirectedFromDialog;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // The activity is being created.
        setContentView(R.layout.activity_search);
        dataStore = new SelectionUserDataSource(this);
        dataStore.open();
        locationClient = new LocationClient(this, this, this);
        mCardView = (CardUI) findViewById(R.id.cardsview);
        mCardView.setSwipeable(true);
        SharedPreferences sharedPrefs = PreferenceManager.getDefaultSharedPreferences(this);
        debugSetting = sharedPrefs.getBoolean("preference_debug", true);
        Bundle extras = getIntent().getExtras();
        if (extras != null) {
            hadExtras = true;
            redirectedFromDialog = extras.getString("stopAndDepartureName");
        }
        cardHelper = new CardHelper(mCardView, this, locationClient, dataStore);
    }

    private Messages.SelectionDeviceData.Position getPosition() {
        Location location = locationClient.isConnected() ? locationClient.getLastLocation() : null;
        if (location == null) {
            return null;
        }
        long now = System.currentTimeMillis();
        long locationAgeSeconds = (now - location.getTime());
        return Messages.SelectionDeviceData.Position.newBuilder()
                .setLat(location.getLatitude())
                .setLng(location.getLongitude())
                .setAccuracy((int) location.getAccuracy())
                .setTime(locationAgeSeconds)
                .build();
    }

    private Messages.SmartRequest.Builder buildRequest() {
        Messages.SmartRequest.Builder requestBuilder = Messages.SmartRequest.newBuilder()
                .setUserSelection(dataStore.getAllStoredUserActions());
        if (debugSetting) {
            requestBuilder.setDebug(true);
        }
        Messages.SelectionDeviceData.Position position = getPosition();
        if (position != null) {
            requestBuilder.setDeviceData( Messages.SelectionDeviceData.newBuilder().setPosition(position));
        }
        return requestBuilder;
    }

    @Override
    public void onStart() {
        super.onStart();
        locationClient.connect();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu searchmenu) {
        MenuInflater inflater = getMenuInflater();
        inflater.inflate(R.menu.search, searchmenu);
        MenuItem searchViewItem = searchmenu.findItem(R.id.action_search);
        SearchView searchView = (SearchView) searchViewItem.getActionView();
        searchView.setQueryHint("Station name?");
        searchView.setIconifiedByDefault(false);

        final SearchView.OnQueryTextListener queryTextListener = new SearchView.OnQueryTextListener() {
            @Override
            public boolean onQueryTextChange(String newText) {
                if (newText.length() > 1) {
                    Messages.SmartRequest.Builder request = buildRequest();
                    request.setSearchQuery(Messages.SearchQuery.newBuilder().setQuery(newText));
                    cardHelper.loadDataFromServer(request);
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
                    cardHelper.loadDataFromServer(request);
                } else {
                    clearList();
                }
                return true;
            }
        };
        searchView.setOnQueryTextListener(queryTextListener);
        if (hadExtras) {
            //sets the query to whatever was redirected from the dialog. The boolean sets search on/off
            searchView.setQuery(redirectedFromDialog, true);
        } else {
            searchView.requestFocus();
        }
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        switch (item.getItemId()) {
            case R.id.action_beta:
                DialogHelper.showFeedbackDialog(this);
                break;
            default:
                SearchActivity.this.finish();
                break;
        }
        return true;
    }

    private void clearList() {
        mCardView.clearCards();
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
    
    public void undoAction(View view) {
        cardHelper.undoAction(view);
    }

}
