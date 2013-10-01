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

import com.fima.cardsui.objects.Card;
import com.fima.cardsui.views.CardUI;
import com.google.android.gms.common.ConnectionResult;
import com.google.android.gms.common.GooglePlayServicesClient;
import com.google.android.gms.location.LocationClient;

import java.util.ArrayList;
import java.util.List;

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
        NetworkInterface.ResponseCallBack,
        GooglePlayServicesClient.ConnectionCallbacks,
        GooglePlayServicesClient.OnConnectionFailedListener,
        Card.OnCardSwiped,
        DepartureCard.OnCardClickListener {

    private List<Messages.SmartListData> listItems;
    private NetworkInterface network;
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
        network = new NetworkInterface(this);
        network.start();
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
                DialogHelper.showFeedbackDialog(this, network);
                showToast("toast? Toast!");
                break;
            default:
                SearchActivity.this.finish();
                break;
        }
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
        // So we can fine tune it.
        SharedPreferences sharedPrefs = PreferenceManager.getDefaultSharedPreferences(this);
        Float swipeSensitivity = Float.valueOf(sharedPrefs.getString("swipe_factor", "1.0f"));

        listItems = response.getListDataList();
        mCardView.clearCards();
        CardStackBuilder cardStackBuilder = new CardStackBuilder(mCardView)
                .setClickListener(this)
                .setSwipeListener(this)
                .setSwipeSensitivity(swipeSensitivity);

        for (Messages.SmartListData listDataItem :  listItems) {
            boolean isPromoted = dataStore.isPromoted(listDataItem.getSelector());
            cardStackBuilder.setSwipeable(!isPromoted)
                    .buildCard(listDataItem);
        }
        mCardView.addCard(new TaxiCard());
        mCardView.refresh();
        showToast("Loaded " + listItems.size() + " items from server");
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

    @Override
    public void onCardSwiped(Card card, View layout) {
        DepartureCard departureCard = (DepartureCard) card;
        int multiplier = dataStore.storeAction(departureCard.getSelector(),
                SelectionUserDataSource.SelectionType.DEMOTE);
        if (debugSetting) {
          showToast("Demoted with multiplier " + multiplier);
        }
    }

    @Override
    public void onClick(DepartureCard card) {
        Intent dialogIntent = new Intent(this, DialogActivity.class);
        dialogIntent.putExtra(DialogActivity.SMART_LIST_DATA_EXTRA, card.getListData().toByteArray());
        startActivity(dialogIntent);
    }
}
