package se.poochoo.testing;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.io.File;
import java.text.DateFormat;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.regex.Matcher;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import se.locutus.connection.DocumentManager;
import se.locutus.db.PositionMapping;
import se.locutus.db.PositionQuery;
import se.locutus.db.SQLWrapper;
import se.locutus.departuredata.Departure;
import se.locutus.departuredata.Departures;
import se.locutus.departuredata.MetroDeparture;
import se.locutus.departuredata.MetroDepartures;
import se.locutus.util.Clock;
import se.locutus.util.Debug;
import se.poochoo.Adapters;
import se.poochoo.VariableValues;
import se.poochoo.VariableValues.Variable;
import se.poochoo.proto.Messages.DataSelector;
import se.poochoo.proto.Messages.ListItem;
import se.poochoo.proto.Messages.ListItem.TrafficType;
import se.poochoo.proto.Messages.SmartListData;

public class AdaptersTest {

  private long SID = 1L;
  private void mockNextDocumentFromFile(String fileName) {
    File sourceData = new File(fileName);
    assertTrue(sourceData.exists());
    DocumentManager.mockNextDocumentWith(sourceData);
  }

  @Before
  public void setup() {
    PositionQuery.disable();
    PositionMapping.injectMappingForTest(
        11, "Bla", 11.0, 11.0, 0);
    SQLWrapper.disable();
    Debug.enable();
  }

  @After
  public void tearDown() {
    Clock.reset();
    SQLWrapper.enable();
    Debug.disable();
  }

  @Test
  public void testSingleMetro() {
    mockNextDocumentFromFile("./testdata/metro.XML");
    MetroDepartures metros = new MetroDepartures(11);
    MetroDeparture metro = (MetroDeparture)metros.getDepartures().get(0);

    SmartListData listData =
        Adapters.fromMetroDeparture(SID, "ooga", metro, System.currentTimeMillis())
        .build();

    assertEquals(SmartListData.newBuilder()
        .setSelector(DataSelector.newBuilder()
            .setSid(SID)
            .setResourceHash("18 Farsta strand".hashCode())
            .setMetro(true))
        .setDisplayItem(ListItem.newBuilder()
            .setDepartureTime("3 min")
            .setDepartureName("18 Farsta strand")
            .setStopName("ooga")
            .setDepartureColor(VariableValues.getCurrentScoreFor(Variable.METRO_COLOR_GREEN))
            .setSecondsLeft(3 * 60)
            .setRealtime(true)
            .setTrafficType(TrafficType.METRO))
        .build(), listData);
  }

  @Test
  public void testDepartures() throws ParseException {
    mockNextDocumentFromFile("./testdata/deps2.XML");
    String mockTime = "2012-12-21T10:30:43";
    long currentTime = Departure.TIMESTAMP.parse(mockTime).getTime();
    Clock.setTimeForTest(currentTime);
    Departures departures = new Departures(11);
    Departure departure = departures.getDepartures().get(0);

    SmartListData listData =
        Adapters.fromDeparture(SID, "ooga", currentTime, departure)
        .build();

    assertEquals(SmartListData.newBuilder()
        .setSelector(DataSelector.newBuilder()
            .setSid(SID)
            .setResourceHash("69K Tomteboda".hashCode()))
        .setDisplayItem(ListItem.newBuilder()
            .setDepartureTime("7 min")
            .setDepartureName("69K Tomteboda")
            .setStopName("ooga")
            .setDepartureColor(VariableValues.getCurrentScoreFor(Variable.BUS_COLOR_RED))
            .setSecondsLeft(450)
            .setRealtime(true)
            .setTrafficType(TrafficType.BUS))
        .build(), listData);
  }

  @Test
  public void testLine2Parsing() {
    String line2 = "19 Hagsätra  18 min,    18 Farsta strand  3:26";
    Matcher matcher = Adapters.DEPARTURE_MATCH_MIN.matcher(line2);
    assertTrue(matcher.find());
    assertEquals("19 Hagsätra  ", matcher.group(1));
    assertEquals("18 min", matcher.group(2));

    Matcher matcher2 = Adapters.DEPARTURE_MATCH_TIME_MATCHER.matcher(line2);
    assertTrue(matcher2.find());
    assertEquals("18 Farsta strand  ", matcher2.group(1));
    assertEquals("3:26", matcher2.group(2));

    line2 = "18 Hässelby str.  26 min,    19 Alvik  3:34";
    matcher = Adapters.DEPARTURE_MATCH_MIN.matcher(line2);
    assertTrue(matcher.find());
    assertEquals("18 Hässelby str.  ", matcher.group(1));
    assertEquals("26 min", matcher.group(2));

    matcher2 = Adapters.DEPARTURE_MATCH_TIME_MATCHER.matcher(line2);
    assertTrue(matcher2.find());
    assertEquals("19 Alvik  ", matcher2.group(1));
    assertEquals("3:34", matcher2.group(2));

    line2 = "18 Hässelby str.  26 min,    19 Alvik  34 min";
    matcher = Adapters.DEPARTURE_MATCH_MIN.matcher(line2);
    assertTrue(matcher.find());
    assertEquals("18 Hässelby str.  ", matcher.group(1));
    assertEquals("26 min", matcher.group(2));

    assertTrue(matcher.find());
    assertEquals("19 Alvik  ", matcher.group(1));
    assertEquals("34 min", matcher.group(2));

    matcher2 = Adapters.DEPARTURE_MATCH_TIME_MATCHER.matcher(line2);
    assertFalse(matcher2.find());
  }

  @Test
  public void testMultipleMetro() throws ParseException {
    String mockTime = "2011-12-11T02:52:43";
    long currentTime = Departure.TIMESTAMP.parse(mockTime).getTime();
    Clock.setTimeForTest(currentTime);
    mockNextDocumentFromFile("./testdata/metro.XML");
    MetroDepartures metros = new MetroDepartures(11);
    MetroDeparture metro = (MetroDeparture)metros.getDepartures().get(0);
 
    List<SmartListData.Builder> listDataList = Adapters.listDataListFromMetroDeparture(
        SID, "ooga", metro, currentTime);

    assertEquals(3, listDataList.size());
    assertEquals(SmartListData.newBuilder()
        .setSelector(DataSelector.newBuilder()
            .setSid(SID)
            .setResourceHash("18 Farsta strand".hashCode())
            .setMetro(true))
        .setDisplayItem(ListItem.newBuilder()
            .setDepartureTime("3 min")
            .setDepartureName("18 Farsta strand")
            .setDepartureColor(VariableValues.getCurrentScoreFor(Variable.METRO_COLOR_GREEN))
            .setStopName("ooga")
            .setRealtime(true)
            .setSecondsLeft(3 * 60)
            .setTrafficType(TrafficType.METRO))
        .build(), listDataList.get(0).build());

    assertEquals(SmartListData.newBuilder()
        .setSelector(DataSelector.newBuilder()
            .setSid(SID)
            .setResourceHash("19 Hagsätra".hashCode())
            .setMetro(true))
        .setDisplayItem(ListItem.newBuilder()
            .setDepartureTime("18 min")
            .setDepartureName("19 Hagsätra")
            .setStopName("ooga")
            .setRealtime(true)
            .setDepartureColor(VariableValues.getCurrentScoreFor(Variable.METRO_COLOR_GREEN))
            .setSecondsLeft(18 * 60)
            .setTrafficType(TrafficType.METRO))
        .build(), listDataList.get(1).build());

    assertEquals(SmartListData.newBuilder()
        .setSelector(DataSelector.newBuilder()
            .setSid(SID)
            .setResourceHash("18 Farsta strand".hashCode())
            .setMetro(true))
        .setDisplayItem(ListItem.newBuilder()
            .setDepartureTime("33 min")
            .setDepartureName("18 Farsta strand")
            .setStopName("ooga")
            .setRealtime(false)
            .setDepartureColor(VariableValues.getCurrentScoreFor(Variable.METRO_COLOR_GREEN))
            .setSecondsLeft(33 * 60)
            .setTrafficType(TrafficType.METRO))
        .build(), listDataList.get(2).build());
    Clock.reset();
  }
  
  @Test
  public void testMultipleMetroMinutesAndTime() throws ParseException {
    VariableValues.setEnabledState(Variable.USE_MIXED_TIMES, true);
    String mockTime = "2011-12-11T02:52:43";
    long currentTime = Departure.TIMESTAMP.parse(mockTime).getTime();
    Clock.setTimeForTest(currentTime);
    mockNextDocumentFromFile("./testdata/metro.XML");
    MetroDepartures metros = new MetroDepartures(11);
    MetroDeparture metro = (MetroDeparture)metros.getDepartures().get(0);
 
    List<SmartListData.Builder> listDataList = Adapters.listDataListFromMetroDeparture(
        SID, "ooga", metro, currentTime);

    assertEquals(3, listDataList.size());
    assertEquals(SmartListData.newBuilder()
        .setSelector(DataSelector.newBuilder()
            .setSid(SID)
            .setResourceHash("18 Farsta strand".hashCode())
            .setMetro(true))
        .setDisplayItem(ListItem.newBuilder()
            .setDepartureTime("3 min (02:55)")
            .setDepartureName("18 Farsta strand")
            .setStopName("ooga")
            .setRealtime(true)
            .setDepartureColor(VariableValues.getCurrentScoreFor(Variable.METRO_COLOR_GREEN))
            .setSecondsLeft(3 * 60)
            .setTrafficType(TrafficType.METRO))
        .build(), listDataList.get(0).build());

    assertEquals(SmartListData.newBuilder()
        .setSelector(DataSelector.newBuilder()
            .setSid(SID)
            .setResourceHash("19 Hagsätra".hashCode())
            .setMetro(true))
        .setDisplayItem(ListItem.newBuilder()
            .setDepartureTime("18 min (03:10)")
            .setDepartureName("19 Hagsätra")
            .setStopName("ooga")
            .setRealtime(true)
            .setDepartureColor(VariableValues.getCurrentScoreFor(Variable.METRO_COLOR_GREEN))
            .setSecondsLeft(18 * 60)
            .setTrafficType(TrafficType.METRO))
        .build(), listDataList.get(1).build());

    assertEquals(SmartListData.newBuilder()
        .setSelector(DataSelector.newBuilder()
            .setSid(SID)
            .setResourceHash("18 Farsta strand".hashCode())
            .setMetro(true))
        .setDisplayItem(ListItem.newBuilder()
            .setDepartureTime("33 min (3:26)")
            .setRealtime(false)
            .setDepartureName("18 Farsta strand")
            .setStopName("ooga")
            .setDepartureColor(VariableValues.getCurrentScoreFor(Variable.METRO_COLOR_GREEN))
            .setSecondsLeft(33 * 60)
            .setTrafficType(TrafficType.METRO))
        .build(), listDataList.get(2).build());
    Clock.reset();
    VariableValues.setEnabledState(Variable.USE_MIXED_TIMES, false);
  }

  @Test
  public void testMultipleSpaces() {
    mockNextDocumentFromFile("./testdata/metro.XML");
    MetroDepartures metros = new MetroDepartures(11);
    MetroDeparture metro = (MetroDeparture)metros.getDepartures().get(3);

    List<SmartListData.Builder> listDataList = Adapters.listDataListFromMetroDeparture(
        SID, "ooga", metro, System.currentTimeMillis());

    assertEquals(3, listDataList.size());
    assertEquals(SmartListData.newBuilder()
        .setSelector(DataSelector.newBuilder()
            .setSid(SID)
            .setResourceHash("14 Mörby centrum".hashCode())
            .setMetro(true))
        .setDisplayItem(ListItem.newBuilder()
            .setDepartureTime("12 min")
            .setDepartureName("14 Mörby centrum")
            .setStopName("ooga")
            .setRealtime(true)
            .setDepartureColor(VariableValues.getCurrentScoreFor(Variable.METRO_COLOR_RED))
            .setSecondsLeft(12 * 60)
            .setTrafficType(TrafficType.METRO))
        .build(), listDataList.get(0).build());

  }

  @Test
  public void testMinutesLeftFromTime() throws ParseException {
    DateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSSZ");
    Date date = dateFormat.parse("2001-07-04T12:08:56.235+0200");
    assertEquals(1, Adapters.minutesLeftFromTime("12:10", date.getTime()));
    assertEquals(718, Adapters.minutesLeftFromTime("00:07", date.getTime()));
    date = dateFormat.parse("2001-07-04T23:35:56.235+0200");
    assertEquals(9, Adapters.minutesLeftFromTime("23:45", date.getTime()));
    assertEquals(60, Adapters.minutesLeftFromTime("00:36", date.getTime()));
  }

  @Test
  public void testToHourMintes() throws ParseException {
    DateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSSZ");
    Date date = dateFormat.parse("2001-07-04T12:08:56.235+0200");
    assertEquals("12:08", Adapters.hoursAndMinutesFromTimeStamp(date.getTime()));
  }
}
