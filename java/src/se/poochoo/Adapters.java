package se.poochoo;

import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.GregorianCalendar;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.google.common.annotations.VisibleForTesting;
import com.google.common.collect.Lists;

import se.locutus.departuredata.Departure;
import se.locutus.departuredata.MetroDeparture;
import se.poochoo.VariableValues.Variable;
import se.poochoo.proto.Messages.DataSelector;
import se.poochoo.proto.Messages.ListItem;
import se.poochoo.proto.Messages.SmartListData;
import se.poochoo.proto.Messages.ListItem.TrafficType;

public class Adapters {
  // For parsing the second line, "18 H�sselby str.  26 min,    19 Alvik  3:34";
  public static final Pattern DEPARTURE_MATCH_MIN =
      Pattern.compile("(\\d\\d\\s\\D+)(\\d+?\\smin\\.?)");
  public static final Pattern DEPARTURE_MATCH_TIME_MATCHER =
      Pattern.compile("(\\d\\d\\s\\D+)(\\d?\\d:\\d\\d)");
  private static DateFormat HHMM = new SimpleDateFormat("HH:mm");

  @VisibleForTesting
  public static String hoursAndMinutesFromTimeStamp(long ts) {
    return HHMM.format(new Date(ts));
  }

  @VisibleForTesting
  public static int minutesLeftFromTime(String hhmm, long baseTime) {
    if (!hhmm.contains(":")) {
      return 0;
    }
    Calendar calendar = new GregorianCalendar();
    calendar.setTimeInMillis(baseTime);
    calendar = new GregorianCalendar(
        calendar.get(Calendar.YEAR),
        calendar.get(Calendar.MONTH),
        calendar.get(Calendar.DAY_OF_MONTH));
    String[] hhmmSplit = hhmm.split(":");
    int h = Integer.parseInt(hhmmSplit[0]);
    int m = Integer.parseInt(hhmmSplit[1]);
    calendar.add(Calendar.MINUTE, m);
    calendar.add(Calendar.HOUR, h);
    long actual = calendar.getTimeInMillis();
    if (actual < baseTime) {
      calendar.add(Calendar.HOUR, 24);
      actual = calendar.getTimeInMillis();
    }
    return (int)(actual - baseTime) / 1000 / 60;
  }

  private static String buildDepatureTime(int minutes, String hhmm) {
    StringBuilder sb = new StringBuilder();
    sb.append(minutes);
    sb.append(" min");
    if (VariableValues.getEnabledState(Variable.USE_MIXED_TIMES)) {
      sb.append(" (");
      sb.append(hhmm);
      sb.append(")");
    }
    return sb.toString();
  }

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
    int minuteLeft;
    if (departure.minutesAvailable()) {
      minuteLeft = departure.getTickedMinutes(createTime);
    } else {
      minuteLeft = minutesLeftFromTime(departure.timeMatch(), createTime);
    }
    String hhmm = hoursAndMinutesFromTimeStamp(createTime + (minuteLeft * 1000 *60));
    String departureTime = buildDepatureTime(minuteLeft, hhmm);
    return SmartListData.newBuilder()
        .setSelector(dataSelectorForMetroDeparture(sid, departure.getLine1().hashCode()))
        .setDisplayItem(ListItem.newBuilder()
            .setDepartureColor(departure.getColor())
            .setStopName(stopName)
            .setDepartureName(departure.getLine1())
            .setDepartureTime(departureTime)
            .setSecondsLeft(minuteLeft * 60)
            .setRealtime(departure.isRealTime())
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

  public static SmartListData.Builder fromDeparture(long sid, String stopName, long createTime, Departure departure) {
    int seconds = departure.getTickedSeconds(createTime);
    String hhmm = hoursAndMinutesFromTimeStamp(departure.getExpectedTime());
    String departureTime = buildDepatureTime(seconds / 60, hhmm);
    return SmartListData.newBuilder()
        .setSelector(dataSelectorForDeparture(sid, departure))
        .setDisplayItem(ListItem.newBuilder()
            .setDepartureColor(departure.getColor())
            .setStopName(stopName)
            .setTrafficType(departure.getTrafficType().trafficTypeProto)
            .setDepartureName(departure.getLineNumber() + " " + departure.getDestination())
            .setDepartureTime(departureTime)
            .setRealtime(departure.isRealTime())
            .setSecondsLeft(seconds));
  }

  public static List<SmartListData.Builder> listDataListFromMetroDeparture( 
      long sid, String stopName, MetroDeparture departure,
      long createTime) {
    List<SmartListData.Builder> list = Lists.newArrayList();
    int minuteLeft = 0;
    if (departure.minutesAvailable()) {
      minuteLeft = departure.getTickedMinutes(createTime);
    } else {
      minuteLeft = minutesLeftFromTime(departure.timeMatch(), createTime);
    }
    String hhmm = hoursAndMinutesFromTimeStamp(createTime + (minuteLeft * 1000 *60));
    String departureTime = buildDepatureTime(minuteLeft, hhmm);

    addAfterChecks(list, SmartListData.newBuilder()
        .setSelector(dataSelectorForMetroDeparture(sid, departure.getLine1().hashCode()))
        .setDisplayItem(ListItem.newBuilder()
            .setRealtime(departure.isRealTime())
            .setDepartureColor(departure.getColor())
            .setStopName(stopName)
            .setDepartureName(departure.getLine1())
            .setDepartureTime(departureTime)
            .setSecondsLeft(minuteLeft*60)
            .setTrafficType(TrafficType.METRO)));

    String row2 = departure.getDisplayRow2();
    Matcher m = DEPARTURE_MATCH_MIN.matcher(row2);
    while (m.find()) {
      ListItem.Builder listItem = fromMatcher(m);
      String line1 = listItem.getDepartureName();
      int minutes = 0;
      boolean realtimeMinutes = false;
      if (listItem.getDepartureTime().contains(" ")) {
        realtimeMinutes = !listItem.getDepartureTime().endsWith(".");
        minutes = Integer.parseInt(listItem.getDepartureTime().split(" ")[0]);
      }
      hhmm = hoursAndMinutesFromTimeStamp(createTime + (minutes * 1000 *60));
      departureTime = buildDepatureTime(minutes, hhmm);
      addAfterChecks(list, SmartListData.newBuilder()
          .setSelector(dataSelectorForMetroDeparture(sid, line1.hashCode()))
          .setDisplayItem(listItem
              .setRealtime(realtimeMinutes)
              .setDepartureColor(departure.getColor())
              .setDepartureTime(departureTime)
              .setStopName(stopName)
              .setSecondsLeft(minutes*60)
              ));
    }
    m = DEPARTURE_MATCH_TIME_MATCHER.matcher(row2);
    while (m.find()) {
      ListItem.Builder listItem = fromMatcher(m);
      String line1 = listItem.getDepartureName();
      departureTime = listItem.getDepartureTime();
      int minutes = minutesLeftFromTime(departureTime, createTime);
      hhmm = departureTime;
      departureTime = buildDepatureTime(minutes, hhmm);
      addAfterChecks(list, SmartListData.newBuilder()
          .setSelector(dataSelectorForMetroDeparture(sid, line1.hashCode()))
          .setDisplayItem(listItem
              .setRealtime(false)
              .setDepartureColor(departure.getColor())
              .setStopName(stopName)
              .setDepartureTime(departureTime)
              .setSecondsLeft(minutes*60)
              ));
    }
    return list;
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
