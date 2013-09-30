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
import android.preference.PreferenceManager;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.Toast;

import com.fima.cardsui.objects.Card;
import com.fima.cardsui.views.CardUI;
import com.google.android.gms.common.ConnectionResult;
import com.google.android.gms.common.GooglePlayServicesClient;
import com.google.android.gms.location.LocationClient;

import java.util.List;

import se.poochoo.cardsui.DepartureCard;
import se.poochoo.cardsui.TaxiCard;
import se.poochoo.db.SelectionUserDataSource;
import se.poochoo.net.NetworkInterface;
import se.poochoo.proto.Messages.UserFeedbackData;
import se.poochoo.proto.Messages.SelectionDeviceData;
import se.poochoo.proto.Messages.SmartResponse;
import se.poochoo.proto.Messages.SmartRequest;
import se.poochoo.proto.Messages.SmartListData;

public class MainActivity extends Activity  implements
        NetworkInterface.ResponseCallBack,
        GooglePlayServicesClient.ConnectionCallbacks,
        GooglePlayServicesClient.OnConnectionFailedListener,
        Card.OnCardSwiped,
        DepartureCard.OnCardClickListener {

    public static final SelectionDeviceData.Position mockPosition = SelectionDeviceData.Position.newBuilder()
        // Static position in the middle of Stockholm. Used when the real one is not available.
        .setLat(59.327585)
        .setLng(18.064957)
        .build();

    private ListView listView;
    private List<RowItem> rowItems;
    private List<SmartListData> listItems;
    private NetworkInterface network;
    private LocationClient locationClient;
    private SelectionUserDataSource dataStore;
    private boolean debugSetting;

    private CardUI mCardView;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        network = new NetworkInterface(this);
        network.start();
        dataStore = new SelectionUserDataSource(this);
        dataStore.open();
        locationClient = new LocationClient(this, this, this);

        mCardView = (CardUI) findViewById(R.id.cardsview);
        mCardView.setSwipeable(true);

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
        network.close();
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
            showToast("Using mocked location");
            return mockPosition;
        }
        long now = System.currentTimeMillis();
        long locationAgeSeconds = (now - location.getTime()) / 1000;
        showToast("Using location from " + locationAgeSeconds);
        return SelectionDeviceData.Position.newBuilder()
                .setLat(location.getLatitude())
                .setLng(location.getLongitude())
                .setAccuracy((int) location.getAccuracy())
                .build();
    }

    private SmartRequest.Builder buildRequest() {
        return SmartRequest.newBuilder()
            .setDebug(debugSetting)
            .setUserSelection(dataStore.getAllStoredUserActions())
            .setDeviceData(SelectionDeviceData.newBuilder()
                    .setPosition(getPosition()));
    }

    private void loadDataFromServer() {
        LinearLayout dataLoadProgress = (LinearLayout) findViewById(R.id.dataLoadProgress);
        dataLoadProgress.setVisibility(View.VISIBLE);
        network.sendRequest(buildRequest(), 20000, this);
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
        MenuInflater inflater = getMenuInflater();
        inflater.inflate(R.menu.main, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        switch (item.getItemId()) {
            case R.id.action_beta:
                showFeedbackDialog(this, network);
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

        return true;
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
                }
                LinearLayout dataLoadProgress = (LinearLayout) findViewById(R.id.dataLoadProgress);
                dataLoadProgress.setVisibility(View.GONE);
            }
        });
    }

    private void processServerResponse(SmartResponse response) {
        // So we can fine tune it.
        SharedPreferences sharedPrefs = PreferenceManager.getDefaultSharedPreferences(this);
        Float swipeSensitivity = Float.valueOf(sharedPrefs.getString("swipe_factor", "1.0f"));

        listItems = response.getListDataList();
        mCardView.clearCards();
        for (SmartListData listDataItem :  listItems) {
            DepartureCard departureCard = DepartureCard.fromSmartListDataProto(listDataItem);
            departureCard.setOnCardSwipedListener(this);
            departureCard.setListener(this);
            departureCard.setSwipeSensitivity(swipeSensitivity);
            // If this item is promoted, the user can not swipe it.
            boolean isPromoted = dataStore.isPromoted(listDataItem.getSelector());
            departureCard.setSwipeable(!isPromoted);
            mCardView.addCard(departureCard);
        }
        mCardView.addCard(new TaxiCard());
        mCardView.refresh();
        showToast("Loaded " + listItems.size() + " items from server");
    }

    @Override
    public void onConnected(Bundle bundle) {
        showToast("Location now available :) Reloading :)");
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                loadDataFromServer();
            }
        });
    }

    @Override
    public void onDisconnected() {
        showToast("Location disconnected :( ");
    }

    private final int CONNECTION_FAILURE_RESOLUTION_REQUEST = 0xdeadbeef;

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        switch (requestCode) {
            case CONNECTION_FAILURE_RESOLUTION_REQUEST:
                switch (resultCode) {
                    case Activity.RESULT_OK :
                        break;
                }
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
            showToast("No location. Hello emulator?");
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
        int multiplier = dataStore.storeAction(departureCard.getSelector(),
                SelectionUserDataSource.SelectionType.DEMOTE);
        showToast("Demoted with multiplier " + multiplier);
    }


    public static boolean showFeedbackDialog(Activity context, final NetworkInterface network) {
        if (!network.canSendFeedback()) {
          return false;
        }

        final AlertDialog.Builder betaDialogBuilder = new AlertDialog.Builder(context);
        LayoutInflater betaDialogInflater = context.getLayoutInflater();
        final View view = betaDialogInflater.inflate(R.layout.dialog_beta, null);
        final EditText gotText = (EditText)view.findViewById(R.id.betaDialogEditTextGot);
        final EditText wantedText = (EditText)view.findViewById(R.id.betaDialogEditTextWanted);

        betaDialogBuilder
                .setIcon(R.drawable.action_beta)
                .setTitle(R.string.betaDialogTitle)
                .setView(view)
                .setCancelable(true)
                .setPositiveButton(R.string.betaDialogButtonRight, new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface dialog, int id) {
                        String gotString = gotText.getText().toString();
                        String wantedString = wantedText.getText().toString();
                        network.sendUserFeedbackRequest(UserFeedbackData.newBuilder().setMessage(gotString + wantedString).build());
                    }
                })
                .setNegativeButton(R.string.betaDialogButtonLeft, new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface dialog, int id) {
                    }
                });

        AlertDialog alertDialog = betaDialogBuilder.create();
        alertDialog.show();
        return true;
    }

    @Override
    public void onClick(DepartureCard card) {
        Intent dialogIntent = new Intent(this, DialogActivity.class);
        dialogIntent.putExtra(DialogActivity.SMART_LIST_DATA_EXTRA, card.getListData().toByteArray());
        startActivity(dialogIntent);
    }
}
