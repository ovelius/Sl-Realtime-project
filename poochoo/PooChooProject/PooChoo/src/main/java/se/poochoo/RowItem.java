package se.poochoo;

import java.util.HashMap;

import se.poochoo.proto.Messages.ListItem;

/**
 * Created by Theo on 2013-09-15.
 */
public class RowItem {
    public static RowItem fromListItemProto(ListItem listItem) {
        return new RowItem(
            TRAFFIC_TYPE_IMAGE_RESOURCES[0],
            listItem.getDepartureTime(),
            listItem.getDepartureName(),
            listItem.getDepartureName(),
            "Not supported");
    }

    // TODO: Theo: Add tram and train icons.
    private static final Integer[] TRAFFIC_TYPE_IMAGE_RESOURCES = {
            R.drawable.bus_icon, R.drawable.subway_icon,
    };

    private int typeImage;
    private String timeText;
    private String stationText;
    private String directionText;
    private String messageText;

    public RowItem(int typeImage, String timeText, String stationText, String directionText, String messageText) {
        this.typeImage = typeImage;
        this.timeText = timeText;
        this.stationText = stationText;
        this.directionText = directionText;
        this.messageText = messageText;
    }
    public int gettypeImage() {
        return typeImage;
    }
    public void settypeImage(int typeImage) {
        this.typeImage = typeImage;
    }
    public String getdirectionText() {
        return directionText;
    }
    public void setdirectionText(String directionText) {
        this.directionText = directionText;
    }
    public String gettimeText() {
        return timeText;
    }
    public void settimeText(String timeText) {
        this.timeText = timeText;
    }
    public String getstationText() {
        return stationText;
    }
    public void setstationText(String stationText) {
        this.stationText = stationText;
    }
    public String getmessageText() {
        return messageText;
    }
    public void setmessageText(String messageText) {
        this.messageText = messageText;
    }
    @Override
    public String toString() {
        return timeText + "\n" + stationText + directionText + messageText;
    }
}
