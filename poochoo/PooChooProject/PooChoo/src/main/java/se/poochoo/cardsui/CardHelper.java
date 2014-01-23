package se.poochoo.cardsui;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.CountDownTimer;
import android.preference.PreferenceManager;
import android.provider.Settings;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.Toast;

import se.poochoo.cardsui.objects.Card;
import se.poochoo.cardsui.views.CardUI;

import java.util.ArrayList;
import java.util.List;

import se.poochoo.DialogActivity;
import se.poochoo.DialogHelper;
import se.poochoo.LocationHelper;
import se.poochoo.R;
import se.poochoo.db.SelectionUserDataSource;
import se.poochoo.net.NetworkInterface;
import se.poochoo.proto.Messages;

/**
 * A class to help add and remove cards based on actions and events in the activity.
 */
public class CardHelper implements NetworkInterface.ResponseCallBack,
        DepartureCard.OnCardClickListener,
        Card.OnCardSwiped {

    public static interface RequestProvider {
        public Messages.SmartRequest.Builder get();
    }
    private static final int NETWORK_TIMEOUT = 20*1000;
    // After this amount of time the view will reload.
    //private final static int TICKER_TIMEOUT = 2*60*1000;
    private final static int TICKER_TIMEOUT = 20*1000;
    // How often we should update the list and change the minutes left and stuff.
    //TODO: Stupid blinking that occurs when the cards content update.
    private final static int TICK_DELAY = 5*1000;

    public static final int DEPARTURE_DIALOG = 0xdead + 1;

    private final CardUI cardUI;
    private final Activity activity;
    private final SelectionUserDataSource dataStore;
    private RequestProvider requestProvider;
    private CardTicker ticker;
    private List<DepartureCard> listItems = new ArrayList<DepartureCard>();
    private CardUnswipeData lastDismissedCard;
    private Menu activityMenu;

    //Animationdeclaration start
    AnimatorSet loadingDataAnimationHolder = new AnimatorSet();
    AnimatorSet timeTickerAnimationHolder = new AnimatorSet();
    AnimatorSet turnToTransparantAnimationHolder = new AnimatorSet();
    AnimatorSet turnToSolidAnimationHolder = new AnimatorSet();
    //Animationdeclaration end

    public static int[] errorImageAndMessageIds(NetworkInterface.Status problem) {
        int[] ids = new int[2];
        switch (problem){
            case NOT_CONNECTED:
                //network trouble :/
                ids[0] = R.drawable.card_error_signal;
                ids[1] = R.string.errorTextNotConnected;
                break;
            case EMPTY_RESPONSE:
                if (!LocationHelper.hasFreshLocation()) {
                    //not even close to a position on the user :/
                    ids[0] = R.drawable.card_error_location;
                    ids[1] = R.string.errorTextEmptyResponseNoPosition;
                    break;
                } else {
                    ids[0] = R.drawable.card_error_departures;
                    ids[1] = R.string.errorTextEmptyResponseNoDepartures;
                    break;
                }
            case TIMEOUT:
                //server not reachable outage :/
                ids[0] = R.drawable.card_error_server;
                ids[1] = R.string.errorTextTimeout;
                break;
            default:
                //trouble but no idea why
                ids[0] = R.drawable.card_error_bug;
                ids[1] = R.string.errorTextDefault;
                break;
        }
        return ids;
    }

    public CardHelper(CardUI cardUI, Activity activity, SelectionUserDataSource dataStore, RequestProvider requestProvider) {
        this.cardUI = cardUI;
        this.activity = activity;
        this.dataStore = dataStore;
        this.requestProvider = requestProvider;
    }

    @Override
    public void handleResponse(final Messages.SmartResponse response, final NetworkInterface.Status status) {
        if (ticker != null) {
            ticker.stop();
        }
        loading = false;
        activity.runOnUiThread(new Runnable() {
            @Override
            public void run() {
                if (status == NetworkInterface.Status.SUCCESS) {
                    processSuccessfulServerResponse(response);
                } else {
                    createErrorCard(status);
                }
                setRefreshActionMenuState(false);
            }
        });
    }

    /**
     * Load data from the server and populate the cards with the result.
     */
    private boolean loading = false;
    public synchronized void loadDataFromServer() {
        if (!loading) {
            loading = true;
            Messages.SmartRequest.Builder requestBuilder = requestProvider.get();
            setRefreshActionMenuState(true);
            NetworkInterface.provider.get(activity, true)
                    .sendRequest(requestBuilder, NETWORK_TIMEOUT, this);
        }
    }

    /**
     * Add a card that brings up the call taxi flow when touched.
     */
    public void addTaxiCard() {
        Messages.SmartRequest.Builder requestBuilder = requestProvider.get();
        Messages.SelectionDeviceData.Position position = null;
        if (requestBuilder.hasDeviceData() && requestBuilder.getDeviceData().hasPosition()) {
            position = requestBuilder.getDeviceData().getPosition();
        }
        final Messages.SelectionDeviceData.Position setPosition = position;
        TaxiCard taxiCard = new TaxiCard();
        taxiCard.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                DialogHelper.showTaxiDialog(activity, setPosition);
            }
        });
        taxiCard.setSwipeable(false);
        cardUI.addCard(taxiCard);
    }

    //Add first time help-guide-demo-card stuff
    public void addGuideCard() {
        GuideCard guideCard = new GuideCard(activity);
        cardUI.addCard(guideCard);
        }

    /**
     * Refresh the promotion status for all cards matching the departure.
     * @param selector
     * @param promoted
     */
    public void setPromoteStatus(Messages.DataSelector selector, boolean promoted) {
        for (DepartureCard listCard : listItems) {
            if (listCard.getSelector().equals(selector)) {
                listCard.setSwipeable(!promoted);
            }
        }
        cardUI.refresh();
    }

    /**
     * Try to handle a problem with a user friendly message.
     * @param problem
     */
    public void createErrorCard(final NetworkInterface.Status problem){
        animationControl(4);
        if (problem == NetworkInterface.Status.SUCCESS) {
            throw new RuntimeException("This isn't a problem...?");
        }
        cardUI.clearCards();
        int[] errorImageAndMessage = errorImageAndMessageIds(problem);
        ErrorCard errorCard = new ErrorCard(errorImageAndMessage[0], errorImageAndMessage[1]);
        cardUI.addCard(errorCard);
        errorCard.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                switch (problem){
                    case EMPTY_RESPONSE:
                        if (LocationHelper.hasFreshLocation()) {
                            activity.startActivity(new Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS));
                            break;
                        } else {
                            break;
                        }
                    case TIMEOUT:
                        break;
                    case NOT_CONNECTED:
                        activity.startActivity(new Intent(Settings.ACTION_WIFI_SETTINGS));
                        break;
                    default:
                        break;
                }
            }
        });

        //Add taxi card as a alternative for the user.
        addTaxiCard();
        cardUI.refresh();
    }

    private void processSuccessfulServerResponse(Messages.SmartResponse response) {
        if (response.getListDataCount() == 0) {
            createErrorCard(NetworkInterface.Status.EMPTY_RESPONSE);
            return;
        }
        // So we can fine tune it.
        SharedPreferences sharedPrefs = PreferenceManager.getDefaultSharedPreferences(activity);
        Float swipeSensitivity = Float.valueOf(sharedPrefs.getString("swipe_factor", "0.01f"));

        listItems = new ArrayList<DepartureCard>();
        cardUI.clearCards();
        if(DialogHelper.shouldHandleOneTimeEvent(activity, R.string.card_guide_string_title, 1)){
            addGuideCard();
        }
        CardStackBuilder cardStackBuilder = new CardStackBuilder(cardUI)
                .setClickListener(this)
                .setSwipeListener(this)
                .setSwipeSensitivity(swipeSensitivity);

        for (Messages.SmartListData listDataItem :  response.getListDataList()) {
            boolean isPromoted = dataStore.isPromoted(listDataItem.getSelector());
            listItems.add(
                    cardStackBuilder.setSwipeable(!isPromoted)
                            .buildCard(listDataItem));
        }

        addTaxiCard();
        ticker = new CardTicker(this, listItems, System.currentTimeMillis(), cardUI,
                TICKER_TIMEOUT, TICK_DELAY);
        ticker.start();
    }

    @Override
    public void onClick(DepartureCard card) {
        Intent dialogIntent = new Intent(activity, DialogActivity.class);
        dialogIntent.putExtra(DialogActivity.SMART_LIST_DATA_EXTRA, card.getListData().toByteArray());
        activity.startActivityForResult(dialogIntent, DEPARTURE_DIALOG);
    }

    @Override
    public void onCardSwiped(Card card, View layout) {
        final View undoButton = activity.findViewById(R.id.undoButton);
        DepartureCard departureCard = (DepartureCard) card;
        storeDismissData(departureCard);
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

    public void undoAction(View view) {
        final View undoButton = activity.findViewById(R.id.undoButton);
        CardUnswipeData dismissedCard = lastDismissedCard;
        lastDismissedCard = null;
        if (dismissedCard != null) {
            DepartureCard restoreCard = dismissedCard.getCard();
            cardUI.addCardAt(restoreCard, restoreCard.getIndexInStack());
            dataStore.storeAction(
                    restoreCard.getSelector(),
                    dismissedCard.getSelectionType(),
                    dismissedCard.getMultiplier());
            undoButton.setVisibility(View.GONE);
            cardUI.refresh();
        }
    }

    public void setActivityMenu(Menu activityMenu) {
        this.activityMenu = activityMenu;
    }

    private void setRefreshActionMenuState(final boolean isRefreshing) {
        //Prepare the animations - start
        setupAnimations();
        //Prepare the animations - end
        if (activityMenu != null) {
            final MenuItem refreshItem = activityMenu.findItem(R.id.action_refresh);
            View dataLoadProgress = activity.findViewById(R.id.dataLoadProgress);
            if (refreshItem != null) {
                if (isRefreshing) {
                    refreshItem.setActionView(R.layout.menu_refresh_anim);
                    //dataLoadProgress.setVisibility(View.VISIBLE);
                    //Initiate the loadinganimation
                    animationControl(2);
                } else {
                    refreshItem.setActionView(null);
                    //dataLoadProgress.setVisibility(View.GONE);
                    //Initiate the countdownanimation
                    animationControl(1);
                }
            }
        }
    }

    /**
     * Remove everything from the card stack.
     */
    public void clearCards() {
        if (ticker != null) {
            ticker.stop();
        }
        // TODO: Should we animate this?
        cardUI.clearCards();
    }

    public void pause() {
        if (ticker != null) {
            ticker.stop();
        }
    }

    public String getI18nString(int id) {
        return activity.getString(id);
    }

    //Animation preparation method
    public void setupAnimations(){

        View actionBarDivider = (View) activity.findViewById(R.id.actionBarDivider);
        int screenWidthInt = activity.getResources().getDisplayMetrics().widthPixels;

        //Start of loading data animation
        ObjectAnimator moreLeft = ObjectAnimator.ofInt(actionBarDivider, "left", screenWidthInt/2,  0);
        moreLeft.setDuration(1000);
        ObjectAnimator moreRight = ObjectAnimator.ofInt(actionBarDivider, "right", screenWidthInt/2,  screenWidthInt);
        moreRight.setDuration(1000);

        ObjectAnimator lessLeft = ObjectAnimator.ofInt(actionBarDivider, "left", 0, screenWidthInt/2);
        lessLeft.setDuration(1000);
        ObjectAnimator lessRight = ObjectAnimator.ofInt(actionBarDivider, "right", screenWidthInt,  screenWidthInt/2);
        lessRight.setDuration(1000);

        loadingDataAnimationHolder.play(moreLeft).with(moreRight);
        loadingDataAnimationHolder.play(moreLeft).before(lessLeft);
        loadingDataAnimationHolder.play(lessLeft).with(lessRight);

        loadingDataAnimationHolder.addListener(new AnimatorListenerAdapter() {
            private boolean mCanceled;
            @Override
            public void onAnimationStart(Animator animation) {
                mCanceled = false;
            }
            @Override
            public void onAnimationCancel(Animator animation) {
                mCanceled = true;
            }
            @Override
            public void onAnimationEnd(Animator animation) {
                if (!mCanceled) {
                    animation.start();
                }}});
        //End of loading data animation

        //Start of countdown until new data animation
        ObjectAnimator timeTickerAnimation = ObjectAnimator.ofInt(actionBarDivider, "left", 0, screenWidthInt);
        timeTickerAnimation.setDuration(TICKER_TIMEOUT);

        timeTickerAnimationHolder.play(timeTickerAnimation);
        //End of countdown until new data animation

        //Start of turn to transparant animation
        ObjectAnimator turnToTransparantAnimation = ObjectAnimator.ofFloat(actionBarDivider, "alpha", 0.0f ,1.0f );
        turnToTransparantAnimation.setDuration(500);

        turnToTransparantAnimationHolder.play(turnToTransparantAnimation);
        //End of turn to transparant animation

        //Start of turn to solid animation
        ObjectAnimator turnToSolidAnimation = ObjectAnimator.ofFloat(actionBarDivider, "alpha",0.0f );
        turnToSolidAnimation.setDuration(500);

        turnToSolidAnimationHolder.play(turnToSolidAnimation);
        //End of turn to solid animation
    }

    //Animation control method
    //TODO: make into enum
    public void animationControl(int AnimationState){
        if (AnimationState == 1){
        //COUNTDOWN
            loadingDataAnimationHolder.cancel();
            timeTickerAnimationHolder.start();
            turnToTransparantAnimationHolder.cancel();
            turnToSolidAnimationHolder.cancel();
        } else if (AnimationState == 2){
        //LOADING
            loadingDataAnimationHolder.start();
            timeTickerAnimationHolder.cancel();
            turnToTransparantAnimationHolder.start();
            turnToSolidAnimationHolder.cancel();
        } else if (AnimationState == 3){
        //TURN_TO_SOLID
            loadingDataAnimationHolder.cancel();
            timeTickerAnimationHolder.cancel();
            turnToTransparantAnimationHolder.cancel();
            turnToSolidAnimationHolder.start();
        } else {
            //TURN_TO_TRANSPARANT
            loadingDataAnimationHolder.cancel();
            timeTickerAnimationHolder.cancel();
            turnToTransparantAnimationHolder.start();
            turnToSolidAnimationHolder.cancel();
        }
    }
}