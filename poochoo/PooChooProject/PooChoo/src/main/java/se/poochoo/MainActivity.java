package se.poochoo;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.IntentSender;
import android.content.SharedPreferences;
import android.location.Location;
import android.net.Uri;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.preference.PreferenceManager;
import android.util.Log;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.Toast;

import com.fima.cardsui.objects.Card;
import com.fima.cardsui.views.CardUI;
import com.google.android.gms.common.ConnectionResult;
import com.google.android.gms.common.GooglePlayServicesClient;
import com.google.android.gms.location.LocationClient;
import com.google.protobuf.InvalidProtocolBufferException;

import java.util.ArrayList;
import java.util.List;

import se.poochoo.cardsui.CardUnswipeData;
import se.poochoo.cardsui.DepartureCard;
import se.poochoo.cardsui.ErrorCard;
import se.poochoo.cardsui.TaxiCard;
import se.poochoo.db.SelectionUserDataSource;
import se.poochoo.net.NetworkInterface;
import se.poochoo.proto.Messages.DataSelector;
import se.poochoo.proto.Messages.SelectionDeviceData;
import se.poochoo.proto.Messages.SmartResponse;
import se.poochoo.proto.Messages.SmartRequest;
import se.poochoo.proto.Messages.SmartListData;

public class MainActivity extends Activity  implements
        NetworkInterface.ResponseCallBack,
        GooglePlayServicesClient.ConnectionCallbacks,
        GooglePlayServicesClient.OnConnectionFailedListener,
        Card.OnCardSwiped,
        DepartureCard.OnCardClickListener{

    private LocationClient locationClient;
    private SelectionUserDataSource dataStore;
    private boolean debugSetting;

    private CardUI mCardView;
    private List<DepartureCard> listItems;
    private CardUnswipeData lastDismissedCard;

    private View undoButton;

    private Menu optionsMenu;

    public int errorImage;
    public String errorText;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        dataStore = new SelectionUserDataSource(this);
        dataStore.open();
        locationClient = new LocationClient(this, this, this);

        mCardView = (CardUI) findViewById(R.id.cardsview);
        mCardView.setSwipeable(true);

        undoButton = findViewById(R.id.undoButton);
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
        NetworkInterface.provider.get(this, true).sendRequest(buildRequest(), 20000, this);
    }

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
                Toast.makeText(this, "Action action_about selected", Toast.LENGTH_SHORT)
                        .show();
                Intent aboutintent = new Intent(this, AboutActivity.class);
                startActivity(aboutintent);
                break;

            case R.id.action_help:
                Toast.makeText(this, "Action action_help selected", Toast.LENGTH_SHORT)
                        .show();
                Intent helpintent = new Intent(this, HelpActivity.class);
                startActivity(helpintent);
                break;

            case R.id.action_community:
                Toast.makeText(this, "action_community selected", Toast.LENGTH_SHORT)
                        .show();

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
    public void handleResponse(final SmartResponse response, final NetworkInterface.Status status) {
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                if (status == NetworkInterface.Status.SUCCESS) {
                    processServerResponse(response);
                } else {
                    showToast("Response status != Success");
                    errorMessageHandler(1);
                }
                findViewById(R.id.dataLoadProgress).setVisibility(View.GONE);
                setRefreshActionMenuState(false);
            }
        });
    }

    private void processServerResponse(SmartResponse response) {
        // So we can fine tune it.
        SharedPreferences sharedPrefs = PreferenceManager.getDefaultSharedPreferences(this);
        Float swipeSensitivity = Float.valueOf(sharedPrefs.getString("swipe_factor", "0.01f"));

        listItems = new ArrayList<DepartureCard>();
        mCardView.clearCards();
        CardStackBuilder cardStackBuilder = new CardStackBuilder(mCardView)
                .setClickListener(this)
                .setSwipeListener(this)
                .setSwipeSensitivity(swipeSensitivity);

        for (SmartListData listDataItem :  response.getListDataList()) {
            boolean isPromoted = dataStore.isPromoted(listDataItem.getSelector());
            listItems.add(
                    cardStackBuilder.setSwipeable(!isPromoted)
                            .buildCard(listDataItem));
        }

        //add taxi card
        addTaxiCard();

        mCardView.refresh();
        if (debugSetting) {
          showToast("Loaded " + listItems.size() + " items from server");
        }
    }

    // TODO: Theo move this code to DialogHelper.
    private void taxiDialog() {
        AlertDialog.Builder taxiDialogBuilder = new AlertDialog.Builder(MainActivity.this);
        taxiDialogBuilder
                .setCancelable(true)
                .setIcon(R.drawable.icon_traffic_taxi)
                .setTitle("Do you really want to call a cab?")
                //.setMessage("cabmessage")
                .setPositiveButton("Yes",new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface dialog,int id) {
                        Intent callTaxiIntent = new Intent(Intent.ACTION_CALL);
                        callTaxiIntent.setData(Uri.parse("tel:08150000"));
                        startActivity(callTaxiIntent);
                    }
                })
                .setNegativeButton("No",new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface dialog,int id) {
                        dialog.cancel();
                    }
                });
        AlertDialog taxiDialog = taxiDialogBuilder.create();
        taxiDialog.show();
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
                    for (DepartureCard listCard : listItems) {
                        if (listCard.getSelector().equals(selector)) {
                            listCard.setSwipeable(!isPromoted);
                        }
                    }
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

    public void errorMessageHandler (int problem){
        switch (problem){
            case 1:
                //network trouble :/
                errorImage = R.drawable.icon_error_badsignal;
                errorText = "Were not able to connect to the internet. Please turn on mobile data/WiFi and try again.";
                break;
            case 2:
                //not even close to a position on the user :/
                errorImage = R.drawable.device_access_location_off;
                errorText = "We dont seem to be able to locate you. Try again after turning on WiFi or GPS, thanks.";
                break;
            case 3:
                //server outage :/
                errorImage = R.drawable.icon_error_serverdown;
                errorText = "We seem to be having an outage with our server. Please try again later";
                break;
            default:
                //trouble but no idea why
                errorImage = R.drawable.icon_error_unknown;
                errorText = "We are squaching bugs as they come but seem to have missed this one. Please report or try again later.";
                break;
        }

        mCardView.clearCards();

        ErrorCard errorCard = new ErrorCard(errorText, errorImage);
        errorCard.setSwipeable(false);
        mCardView.addCard(errorCard);

        //Add taxi card as a alternative for the user.
        addTaxiCard();

        //Create the cards
        mCardView.refresh();
    }

    public void addTaxiCard (){
        TaxiCard taxiCard = new TaxiCard();
        taxiCard.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                taxiDialog();
            }
        });
        taxiCard.setSwipeable(false);
        mCardView.addCard(taxiCard);
    }

}
