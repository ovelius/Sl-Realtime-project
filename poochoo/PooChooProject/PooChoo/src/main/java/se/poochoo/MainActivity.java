package se.poochoo;

import android.app.Activity;
import android.content.Intent;
import android.content.IntentSender;
import android.content.SharedPreferences;
import android.location.Location;
import android.net.Uri;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.preference.PreferenceManager;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.widget.Toast;

import com.fima.cardsui.objects.Card;
import com.fima.cardsui.views.CardUI;
import com.google.android.gms.common.ConnectionResult;
import com.google.android.gms.common.GooglePlayServicesClient;
import com.google.android.gms.location.LocationClient;

import se.poochoo.cardsui.CardHelper;
import se.poochoo.cardsui.CardUnswipeData;
import se.poochoo.cardsui.DepartureCard;
import se.poochoo.db.SelectionUserDataSource;
import se.poochoo.net.NetworkInterface;
import se.poochoo.proto.Messages.DataSelector;
import se.poochoo.proto.Messages.SelectionDeviceData;
import se.poochoo.proto.Messages.SmartRequest;

public class MainActivity extends Activity  implements
        GooglePlayServicesClient.ConnectionCallbacks,
        GooglePlayServicesClient.OnConnectionFailedListener,
        Card.OnCardSwiped,
        DepartureCard.OnCardClickListener{

    private LocationClient locationClient;
    @Deprecated
    private SelectionUserDataSource dataStore;
    private boolean debugSetting;

    @Deprecated
    private CardUI mCardView;
    private CardUnswipeData lastDismissedCard;
    private CardHelper cardHelper;

    private View undoButton;

    private Menu optionsMenu;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        dataStore = new SelectionUserDataSource(this);
        dataStore.open();
        locationClient = new LocationClient(this, this, this);

        CardUI cardUI= (CardUI) findViewById(R.id.cardsview);
        cardUI.setSwipeable(true);
        // We should not use mCardView.
        mCardView = cardUI;

        undoButton = findViewById(R.id.undoButton);
        cardHelper = new CardHelper(cardUI, this, locationClient, dataStore);
    }

    @Override
    public void onStart() {
        super.onStart();
        locationClient.connect();
    }

    @Override
    protected void onStop() {
        super.onStop();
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
        debugSetting = sharedPrefs.getBoolean("preference_debug", true);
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
        return builder;
    }

    private void loadDataFromServer() {
        View dataLoadProgress = findViewById(R.id.dataLoadProgress);
        dataLoadProgress.setVisibility(View.VISIBLE);
        setRefreshActionMenuState(true);
        NetworkInterface.provider.get(this, true).sendRequest(buildRequest(), 20000, cardHelper);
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
        this.optionsMenu = menu;
        MenuInflater inflater = getMenuInflater();
        inflater.inflate(R.menu.main, menu);
        return super.onCreateOptionsMenu(menu);
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        switch (item.getItemId()) {
            case R.id.action_beta:
                DialogHelper.showFeedbackDialog(this);
                break;
            case R.id.action_refresh:
                mCardView.clearCards();
                loadDataFromServer();
                break;
            case R.id.action_search:
                startActivity(new Intent(this, SearchActivity.class));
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
                String url = "https://plus.google.com/communities/115624354906222791380";
                Intent communityintent = new Intent(Intent.ACTION_VIEW);
                communityintent.setData(Uri.parse(url));
                startActivity(communityintent);

                break;

            case R.id.action_share:
                Toast.makeText(this, "Action action_share_app selected", Toast.LENGTH_SHORT)
                        .show();
                break;

            default:
                break;
        }

        return super.onOptionsItemSelected(item);
    }

    public void setRefreshActionMenuState(final boolean isRefreshing) {
        if (optionsMenu != null) {
            final MenuItem refreshItem = optionsMenu.findItem(R.id.action_refresh);
            if (refreshItem != null) {
                if (isRefreshing) {
                    refreshItem.setActionView(R.layout.menu_refresh_anim);
                } else {
                    refreshItem.setActionView(null);
                }
            }
        }
    }


    @Override
    public void onConnected(Bundle bundle) {
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                loadDataFromServer();
            }
        });
    }

    @Override
    public void onDisconnected() {
    }

    private final int CONNECTION_FAILURE_RESOLUTION_REQUEST = 0xdead;
    private final int DEPARTURE_DIALOG = 0xdead + 1;

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        switch (requestCode) {
            case CONNECTION_FAILURE_RESOLUTION_REQUEST:
                switch (resultCode) {
                    case Activity.RESULT_OK :
                        break;
                }
                break;
            case DEPARTURE_DIALOG:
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
                    loadDataFromServer();
                }
            });
        }
    }

    @Override
    public void onCardSwiped(Card card, View layout) {
        DepartureCard departureCard = (DepartureCard) card;
        storeDismissData(departureCard);
        int multiplier = dataStore.storeAction(departureCard.getSelector(),
                SelectionUserDataSource.SelectionType.DEMOTE);
        if (debugSetting) {
            showToast("Demoted with multiplier " + multiplier);
        }
        undoButton.setVisibility(View.VISIBLE);
        new CountDownTimer(7000, 1000) {
            public void onTick(long millisUntilFinished) {
                //gradual transparency? HERE!
            }
            public void onFinish() {
                //what to do when the time runs out?
                undoButton.setVisibility(View.GONE);
            }
        }.start();
    }

    private void storeDismissData(DepartureCard dismissedCard) {
        // It's not possible to demote favorites, so assume it's a demotion.
        int currentMultiplier = dataStore.getCurrentMultiplier(dismissedCard.getSelector(),
                SelectionUserDataSource.SelectionType.DEMOTE);
        lastDismissedCard = new CardUnswipeData(
                currentMultiplier,
                SelectionUserDataSource.SelectionType.DEMOTE,
                dismissedCard);
    }

    @Override
    public void onClick(DepartureCard card) {
        Intent dialogIntent = new Intent(this, DialogActivity.class);
        dialogIntent.putExtra(DialogActivity.SMART_LIST_DATA_EXTRA, card.getListData().toByteArray());
        startActivityForResult(dialogIntent, DEPARTURE_DIALOG);
    }

    public void undoAction(View view) {
        CardUnswipeData dismissedCard = lastDismissedCard;
        lastDismissedCard = null;
        if (dismissedCard != null) {
            DepartureCard restoreCard = dismissedCard.getCard();
            mCardView.addCardAt(restoreCard, restoreCard.getIndexInStack());
            dataStore.storeAction(
                    restoreCard.getSelector(),
                    dismissedCard.getSelectionType(),
                    dismissedCard.getMultiplier());
            undoButton.setVisibility(View.GONE);
            mCardView.refresh();
        }
    }



}
