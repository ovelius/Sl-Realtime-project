package se.poochoo;

import android.app.Activity;
import android.app.SearchManager;
import android.content.Context;
import android.content.Intent;
import android.content.IntentSender;
import android.content.SharedPreferences;
import android.location.Location;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.preference.PreferenceManager;
import android.util.Log;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.RelativeLayout;
import android.widget.SearchView;
import android.widget.Toast;

import com.fima.cardsui.views.CardUI;
import com.google.android.gms.common.ConnectionResult;
import com.google.android.gms.common.GooglePlayServicesClient;
import com.google.android.gms.location.LocationClient;

import se.poochoo.cardsui.CardHelper;
import se.poochoo.db.SelectionUserDataSource;
import se.poochoo.net.NetworkInterface;
import se.poochoo.proto.Messages;
import se.poochoo.proto.Messages.DataSelector;
import se.poochoo.proto.Messages.SelectionDeviceData;
import se.poochoo.proto.Messages.SmartRequest;

public class MainActivity extends Activity implements
        GooglePlayServicesClient.ConnectionCallbacks,
        GooglePlayServicesClient.OnConnectionFailedListener,
        CardHelper.RequestProvider {

    private final int SEARCH_QUERY_TYPE_DELAY = 700; // Milliseconds to wait before searching.
    private final int SEARCH_MIN_QUERY_LENGTH = 2; // Minium characters required for search.
    private final int CONNECTION_FAILURE_RESOLUTION_REQUEST = 0xdead;
    private LocationClient locationClient;
    private String currentSearchQuery;
    private String lastPerformedSearch;

    private LinearLayout search_limiter;
    private Boolean ToggleFilterSubwayBoolean = false;
    private Boolean ToggleFilterTrainBoolean = false;
    private Boolean ToggleFilterTramBoolean = false;
    private Boolean ToggleFilterBusBoolean = false;

    @Deprecated
    private SelectionUserDataSource dataStore;
    private boolean debugSetting;
    private CardHelper cardHelper;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.cards_layout);
        dataStore = new SelectionUserDataSource(this);
        dataStore.open();
        locationClient = new LocationClient(this, this, this);

        CardUI cardUI= (CardUI) findViewById(R.id.cardsview);
        cardUI.setSwipeable(true);
        cardHelper = new CardHelper(cardUI, this, locationClient, dataStore, this);

        search_limiter = (LinearLayout)findViewById(R.id.search_limiter);
    }

    @Override
    public void onStart() {
        super.onStart();
        locationClient.connect();
    }

    @Override
    protected void onStop() {
        super.onStop();
        cardHelper.clearCards();
        locationClient.disconnect();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        NetworkInterface.close();
        dataStore.close();
    }

    @Override
    public void onResume() {
        super.onResume();
        SharedPreferences sharedPrefs = PreferenceManager.getDefaultSharedPreferences(this);
        debugSetting = sharedPrefs.getBoolean("preference_debug", false);
    }

    private SelectionDeviceData.Position getPosition() {
        Location location = locationClient.isConnected() ?  locationClient.getLastLocation() : null;
        if (location == null) {
            return null;
        }
        long now = System.currentTimeMillis();
        long locationAgeSeconds = (now - location.getTime());
        return SelectionDeviceData.Position.newBuilder()
                .setLat(location.getLatitude())
                .setLng(location.getLongitude())
                .setAccuracy((int) location.getAccuracy())
                .setTime(locationAgeSeconds)
                .build();
    }

    private SmartRequest.Builder buildRequest() {
        SelectionDeviceData.Position position = getPosition();
        SmartRequest.Builder builder = SmartRequest.newBuilder()
            .setDebug(debugSetting)
            .setUserSelection(dataStore.getAllStoredUserActions());
        if (position != null) {
            builder.setDeviceData(SelectionDeviceData.newBuilder()
                    .setPosition(position));
        }
        if (currentSearchQuery != null && !currentSearchQuery.equals("")) {
            builder.setSearchQuery(Messages.SearchQuery.newBuilder().setQuery(currentSearchQuery));
        }
        return builder;
    }

    @Deprecated
    private void showToast(final String message) {
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                Toast.makeText(
                        MainActivity.this, message, Toast.LENGTH_LONG)
                        .show();
            }
        });
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        cardHelper.setActivityMenu(menu);
        MenuInflater inflater = getMenuInflater();
        inflater.inflate(R.menu.main, menu);

        final MenuItem refreshItem = menu.findItem(R.id.action_refresh);
        final MenuItem betaItem = menu.findItem(R.id.action_beta);

        MenuItem searchViewItem = menu.findItem(R.id.action_search);
        SearchView searchView = (SearchView) searchViewItem.getActionView();
        searchView.setQueryHint("Station name?");
        searchView.setIconifiedByDefault(true);

        final SearchView.OnQueryTextListener queryTextListener = new SearchView.OnQueryTextListener() {
            @Override
            public boolean onQueryTextChange(String newText) {
                if (currentSearchQuery != null && newText.length() < currentSearchQuery.length()) {
                    // User is removing characters.
                    cardHelper.clearCards();
                } else if (newText.length() >= SEARCH_MIN_QUERY_LENGTH) {
                    // User is typing new characters, schedule search with some delay.
                    lastPerformedSearch = null;
                    preformSearchLater();
                } else if (newText.length() < SEARCH_MIN_QUERY_LENGTH){
                    // User needs to type more characters to continue.
                    cardHelper.clearCards();
                }
                currentSearchQuery = newText;
                return true;
            }

            @Override
            public boolean onQueryTextSubmit(String query) {
                if (query.length() >= SEARCH_MIN_QUERY_LENGTH) {
                    currentSearchQuery = query;
                    cardHelper.loadDataFromServer();
                } else {
                    cardHelper.clearCards();
                    currentSearchQuery = null;
                }
                return true;
            }
        };
        searchView.setOnQueryTextListener(queryTextListener);

        searchView.setOnQueryTextFocusChangeListener(new View.OnFocusChangeListener() {
            @Override
            public void onFocusChange(View view, boolean queryTextFocused) {
                if(!queryTextFocused) {
                    refreshItem.setShowAsAction(MenuItem.SHOW_AS_ACTION_ALWAYS);
                    betaItem.setShowAsAction(MenuItem.SHOW_AS_ACTION_ALWAYS);
                    search_limiter.setVisibility(View.GONE);
                } else {
                    refreshItem.setShowAsAction(MenuItem.SHOW_AS_ACTION_NEVER);
                    betaItem.setShowAsAction(MenuItem.SHOW_AS_ACTION_NEVER);
                    //TODO: this sets the visibility of search limiter
                    //search_limiter.setVisibility(View.VISIBLE);
                }
            }
        });

        return super.onCreateOptionsMenu(menu);
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        switch (item.getItemId()) {
            case R.id.action_beta:
                DialogHelper.showFeedbackDialog(this);
                break;
            case R.id.action_refresh:
                cardHelper.clearCards();
                cardHelper.loadDataFromServer();
                break;
            case R.id.action_search:
                break;
            case R.id.action_settings:
                startActivity(new Intent(this, SettingsActivity.class));
                break;
            case R.id.action_about:
                Intent aboutintent = new Intent(this, AboutActivity.class);
                startActivity(aboutintent);
                break;

            case R.id.action_help:
                Intent helpintent = new Intent(this, HelpActivity.class);
                startActivity(helpintent);
                break;

            case R.id.action_community:
                String url = "http://bit.ly/sl-appen";
                Intent communityintent = new Intent(Intent.ACTION_VIEW);
                communityintent.setData(Uri.parse(url));
                startActivity(communityintent);
                break;

            case R.id.action_share:
                Toast.makeText(this, "Share app selected, but not implemented :)", Toast.LENGTH_SHORT)
                        .show();
                break;

            default:
                break;
        }
        return super.onOptionsItemSelected(item);
    }

    @Override
    public void onConnected(Bundle bundle) {
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                cardHelper.loadDataFromServer();
            }
        });
    }

    @Override
    public void onDisconnected() {
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        switch (requestCode) {
            case CONNECTION_FAILURE_RESOLUTION_REQUEST:
                switch (resultCode) {
                    case Activity.RESULT_OK :
                        break;
                }
                break;
            case CardHelper.DEPARTURE_DIALOG:
                try {
                    DataSelector selector = DataSelector.parseFrom(data.getByteArrayExtra(DialogActivity.LIST_SELECTOR));
                    boolean isPromoted = dataStore.isPromoted(selector);
                    cardHelper.setPromoteStatus(selector, isPromoted);
                } catch (Exception e) {
                    e.printStackTrace();
                    showToast("Failed to parse dialog result");
                }
                break;

        }
    }

    public void undoAction(View view) {
        cardHelper.undoAction(view);
    }

    @Override
    public void onConnectionFailed(ConnectionResult connectionResult) {
        if (connectionResult.hasResolution()) {
            try {
                connectionResult.startResolutionForResult(
                        this,
                        CONNECTION_FAILURE_RESOLUTION_REQUEST);
            } catch (IntentSender.SendIntentException e) {
                e.printStackTrace();
            }
        } else {
            runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    cardHelper.loadDataFromServer();
                }
            });
        }
    }

    @Override
    public SmartRequest.Builder get() {
        return buildRequest();
    }

    private void preformSearchLater() {
        final Handler handler = new Handler();
        handler.postDelayed(new Runnable() {
            @Override
            public void run() {
                // Check that there is a search query.
                if (currentSearchQuery != null && currentSearchQuery.length() >= SEARCH_MIN_QUERY_LENGTH) {
                  // Make sure not to perform search twice for the same query.
                  if (!currentSearchQuery.equals(lastPerformedSearch)) {
                    cardHelper.loadDataFromServer();
                    lastPerformedSearch = currentSearchQuery;
                  }
                }
            }
        }, SEARCH_QUERY_TYPE_DELAY);
    }

    public void onToggleFilterSubwayClicked(View view) {
        // Is the toggle on?
        ImageView dkk = (ImageView)view.findViewById(R.id.toggleFilterSubway);
        if(ToggleFilterSubwayBoolean){
            dkk.setImageResource(R.drawable.icon_traffic_subway_off);
            ToggleFilterSubwayBoolean = false;
        } else {
            dkk.setImageResource(R.drawable.icon_traffic_subway);
            ToggleFilterSubwayBoolean = true;
        }
    }

    public void onToggleFilterTrainClicked(View view) {
        // Is the toggle on?
        ImageView toggleFilterTrain = (ImageView)view.findViewById(R.id.toggleFilterTrain);
        if(ToggleFilterTrainBoolean){
            toggleFilterTrain.setImageResource(R.drawable.icon_traffic_train_off);
            ToggleFilterTrainBoolean = false;
        } else {
            toggleFilterTrain.setImageResource(R.drawable.icon_traffic_train);
            ToggleFilterTrainBoolean = true;
        }
    }

    public void onToggleFilterTramClicked(View view) {
        // Is the toggle on?
        ImageView toggleFilterTram = (ImageView)view.findViewById(R.id.toggleFilterTram);
        if(ToggleFilterTramBoolean){
            toggleFilterTram.setImageResource(R.drawable.icon_traffic_tram_off);
            ToggleFilterTramBoolean = false;
        } else {
            toggleFilterTram.setImageResource(R.drawable.icon_traffic_tram);
            ToggleFilterTramBoolean = true;
        }
    }

    public void onToggleFilterBusClicked(View view) {
        // Is the toggle on?
        ImageView toggleFilterBus = (ImageView)view.findViewById(R.id.toggleFilterBus);
        if(ToggleFilterBusBoolean){
            toggleFilterBus.setImageResource(R.drawable.icon_traffic_bus_off);
            ToggleFilterBusBoolean = false;
        } else {
            toggleFilterBus.setImageResource(R.drawable.icon_traffic_bus);
            ToggleFilterBusBoolean = true;
        }
    }

}
