package se.poochoo;

/**
 * Created by Theo on 2013-09-15.
 */
public class RowItem {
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
