package se.poochoo.cardsui;

import android.os.CountDownTimer;
import android.util.Log;
import android.view.View;

import com.fima.cardsui.views.CardUI;

import java.util.List;

import se.poochoo.proto.Messages.ListItem;
import se.poochoo.proto.Messages.SmartListData;

/**
 * Created by Erik on 2013-10-13.
 * Updates the time shown on the cards when some time has passed.
 */
public class CardTicker {

    private final static int SECONDS_ABOUT_TO_DEPART = 45;
    private final static int SECONDS_DEPARTED = 0;
    private final static int SECONDS_REMOVE_CARD = -30;
    private final static String REMOVE = "remove";

    private final List<DepartureCard> listItems;
    private final long loadTime;
    private final CountDownTimer timer;
    private final CardUI cardUI;
    private final CardHelper helper;

    /**
     * Create a ticker to update the cards with new data as time goes by.
     * @param cardHelper
     * @param listItems
     * @param loadTime
     * @param cards
     * @param reloadTime how long time it takes for the ticker to finish and we reload all cards.
     * @param tickDelay how often to tick.
     */
    public CardTicker(CardHelper cardHelper,
                      List<DepartureCard> listItems,
                      long loadTime,
                      CardUI cards,
                      int reloadTime,
                      int tickDelay) {
        this.helper = cardHelper;
        this.listItems = listItems;
        this.loadTime = loadTime;
        this.cardUI = cards;
        this.timer = new CountDownTimer(reloadTime, tickDelay) {
            public void onTick(long millisUntilFinished) {
                if (tick()) {
                    cardUI.refresh();
                }
            }
            public void onFinish() {
                helper.loadDataFromServer();
            }
        };
    }

    public void start() {
        timer.start();
    }

    public void stop() {
        timer.cancel();
    }

    public boolean tick() {
        boolean ticked = false;
        for (DepartureCard card : listItems) {
            ticked = ticked || tick(card);
        }
        return ticked;
    }

    private String getTickedDepartureTime(DepartureCard card, int currentSeconds, long currentTime) {
        String currentDepartureTime = card.getTimeText();
        int secDiff = (int)(currentTime - loadTime) / 1000;
        int currentMinutes = card.getMinutesLeft();
        int newSeconds = currentSeconds - secDiff;
        int newMinutes = newSeconds / 60;
        // TODO: i18n strings!
        if (currentSeconds >= SECONDS_ABOUT_TO_DEPART && newSeconds <= SECONDS_ABOUT_TO_DEPART) {
          return "About to depart";
        } else if (newSeconds < SECONDS_REMOVE_CARD) {
          card.setTimeText("Departed");
          return REMOVE;
        } else if (newSeconds <= SECONDS_DEPARTED) {
          return "Departed";
        } else if (newMinutes != currentMinutes && newMinutes > 0 && currentDepartureTime.contains(" ")) {
           // Tick down the minutes.
           card.setMinutesLeft(newMinutes);
           String newDepartureTime = currentDepartureTime.substring(currentDepartureTime.indexOf(" "));
           return newMinutes + newDepartureTime;
        }
        return null;
    }

    private boolean tick(DepartureCard card) {
        String departureTime = card.getTimeText();
        int secondsLeft = card.getListData().getDisplayItem().getMinutesLeft();
        long now = System.currentTimeMillis();
        String newDepartureTime = getTickedDepartureTime(card, secondsLeft, now);
        if (REMOVE.equals(newDepartureTime)) {
          markDepartureCardAsDeparted(card);
          return true;
        } else if (newDepartureTime != null) {
          card.setTimeText(newDepartureTime);
          return true;
        }
        return false;
    }

    private void markDepartureCardAsDeparted(DepartureCard card) {
        card.setAlpha(0.3f);
    }
}
