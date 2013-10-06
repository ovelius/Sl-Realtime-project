package se.poochoo;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import se.locutus.departuredata.Departure;
import se.locutus.departuredata.MetroDeparture;
import se.poochoo.proto.Messages.DataSelector;
import se.poochoo.proto.Messages.ListItem;
import se.poochoo.proto.Messages.SmartListData;
import se.poochoo.proto.Messages.ListItem.TrafficType;

public class Adapters {
  // For parsing the second line, "18 Hässelby str.  26 min,    19 Alvik  3:34";
  public static final Pattern DEPARTURE_MATCH_MIN =
      Pattern.compile("(\\d\\d\\s\\D+)(\\d+?\\smin\\.?)");
  public static final Pattern DEPARTURE_MATCH_TIME_MATCHER =
      Pattern.compile("(\\d\\d\\s\\D+)(\\d?\\d:\\d\\d)");

  public static DataSelector dataSelectorForMetroDeparture(long sid, int hash) {
    return DataSelector.newBuilder()
        .setSid(sid)
        .setResourceHash(hash)
        .setMetro(true)
        .build();
  }

  public static SmartListData.Builder fromMetroDeparture(
      long sid, String stopName, MetroDeparture departure,
      long createTime) {
    int minuteLeft = departure.getMinute();
    if (minuteLeft < 0) {
      minuteLeft = 0;
    }
    String departureTime =  departure.getMinutes(createTime, false);
    return SmartListData.newBuilder()
        .setSelector(dataSelectorForMetroDeparture(sid, departure.getLine1().hashCode()))
        .setDisplayItem(ListItem.newBuilder()
            .setStopName(stopName)
            .setDepartureName(departure.getLine1())
            .setDepartureTime(departureTime)
            .setMinutesLeft(minuteLeft)
            .setTrafficType(TrafficType.METRO));
  }

  public static DataSelector dataSelectorForDeparture(long sid, Departure departure) {
    StringBuilder sb = new StringBuilder(departure.getLineNumber());
    sb.append(" ");
    sb.append(departure.getDestination());
    return DataSelector.newBuilder()
        .setSid(sid)
        .setResourceHash((sb.toString()).hashCode())
        .build();
  }

  public static SmartListData.Builder fromDeparture(long sid, String stopName, Departure departure) {
    return SmartListData.newBuilder()
        .setSelector(dataSelectorForDeparture(sid, departure))
        .setDisplayItem(ListItem.newBuilder()
            .setStopName(stopName)
            .setTrafficType(departure.getTrafficType().trafficTypeProto)
            .setDepartureName(departure.getLineNumber() + " " + departure.getDestination())
            .setDepartureTime(departure.getDisplayTime())
            .setMinutesLeft(departure.getMinute()));
  }

  public static void listDataListFromMetroDeparture( 
      long sid, String stopName, MetroDeparture departure,
      long createTime, List<SmartListData.Builder> list) {
    int minuteLeft = departure.getMinute();
    if (minuteLeft < 0) {
      minuteLeft = 0;
    }
    String departureTime =  departure.getMinutes(createTime, false);
    addAfterChecks(list, SmartListData.newBuilder()
        .setSelector(dataSelectorForMetroDeparture(sid, departure.getLine1().hashCode()))
        .setDisplayItem(ListItem.newBuilder()
            .setStopName(stopName)
            .setDepartureName(departure.getLine1())
            .setDepartureTime(departureTime)
            .setMinutesLeft(minuteLeft)
            .setTrafficType(TrafficType.METRO)));

    String row2 = departure.getDisplayRow2();
    Matcher m = DEPARTURE_MATCH_MIN.matcher(row2);
    while (m.find()) {
      ListItem.Builder listItem = fromMatcher(m);
      String line1 = listItem.getDepartureName();
      int minutes = 0;
      if (listItem.getDepartureTime().contains(" ")) {
        minutes = Integer.parseInt(listItem.getDepartureTime().split(" ")[0]);
      }
      addAfterChecks(list, SmartListData.newBuilder()
          .setSelector(dataSelectorForMetroDeparture(sid, line1.hashCode()))
          .setDisplayItem(listItem
              .setStopName(stopName)
              .setMinutesLeft(minutes)
              ));
    }
    m = DEPARTURE_MATCH_TIME_MATCHER.matcher(row2);
    while (m.find()) {
      ListItem.Builder listItem = fromMatcher(m);
      String line1 = listItem.getDepartureName();
      addAfterChecks(list, SmartListData.newBuilder()
          .setSelector(dataSelectorForMetroDeparture(sid, line1.hashCode()))
          .setDisplayItem(listItem
              .setStopName(stopName)
              // TODO: How to get the minutes here?
              //.setMinutesLeft(minuteLeft)
              ));
    }
  }

  private static ListItem.Builder fromMatcher(Matcher m) {
    String departureName = m.group(1).trim().replace(" +", " ");
    String departureTime = m.group(2).trim();
    return ListItem.newBuilder()
        .setDepartureName(departureName)
        .setDepartureTime(departureTime)
        .setTrafficType(TrafficType.METRO);
  }

  /**
   * Sanity check the item before adding it.
   */
  public static void addAfterChecks(List<SmartListData.Builder> list, SmartListData.Builder item) {
    String departureName = item.getDisplayItem().getDepartureName(); 
    if (departureName == null || "".equals(departureName)) {
      return;
    }
    list.add(item);
  }
}
