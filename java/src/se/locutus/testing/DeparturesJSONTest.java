package se.locutus.testing;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.io.File;
import java.util.Scanner;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import se.locutus.db.PositionMapping;
import se.locutus.db.PositionQuery;
import se.locutus.db.SQLWrapper;
import se.locutus.db.TrafficTypes.TrafficType;
import se.locutus.departuredata.Departure;
import se.locutus.departuredata.DeparturesJSON;
import se.locutus.util.Clock;
import se.locutus.util.Debug;
import se.locutus.util.DepartureStatistics;
import se.poochoo.VariableValues;
import se.poochoo.VariableValues.Variable;

public class DeparturesJSONTest {

  @SuppressWarnings("resource")
  private String fileContents(String fileName) throws Exception {
    File f = new File(fileName);
    assertTrue(f.exists());
    return new Scanner(f, "UTF-8").useDelimiter("\\Z").next();
  }

  private DeparturesJSON buildFrom(Long sid, String fileName) throws Exception {
    PositionMapping.injectMappingForTest(sid, "test", 1.0, 1.0, 2);
    return new DeparturesJSON(sid, fileContents(fileName));
  }

  @Before
  public void setup() {
    Debug.enable();
    PositionQuery.enable();
    SQLWrapper.disable();
    DepartureStatistics.setEnabled(false);
  }

  @After
  public void tearDown() {
    Clock.reset();
    Debug.disable();
    DepartureStatistics.setEnabled(true);
  }

  @Test
  public void testBasicExtraction() throws Exception {
    String time = "2013-10-16T23:49:16.3054382+02:00";
    long timeLong = Departure.TIMESTAMP.parse(time).getTime();
    Clock.setTimeForTest(timeLong);

    DeparturesJSON d = buildFrom(1002L, "./testdata/deps.json");
    assertEquals(25, d.getDepartures().size());

    Departure departure = d.getDepartures().get(0);
    assertEquals("Henriksdalsberget", departure.getDestination());
    assertEquals("53", departure.getLineNumber());
    assertEquals("Centralen", departure.getStopAreaName());
    assertEquals(TrafficType.BUS, departure.getTrafficType());
    Clock.setTimeForTest(timeLong - 60*1000);
    assertEquals(1, departure.getTickedMinutes(d.getCreateTime()));
    Clock.setTimeForTest(timeLong - 120*1000);
    assertEquals("2 min", departure.getMinutes(d.getCreateTime(), false));
    assertTrue(departure.isRealTime());

    departure = d.getDepartures().get(24);
    assertEquals("Västerhaninge", departure.getDestination());
    assertEquals("35", departure.getLineNumber());
    assertEquals(TrafficType.TRAIN, departure.getTrafficType());
    Clock.setTimeForTest(timeLong);
    assertEquals(44, departure.getTickedMinutes(d.getCreateTime()));
    assertFalse(departure.isRealTime());
  }

  @Test
  public void testBasicExtraction2() throws Exception {
    String time = "2013-10-21T00:35:10";
    long timeLong = Departure.TIMESTAMP.parse(time).getTime();
    Clock.setTimeForTest(timeLong);

    DeparturesJSON d = buildFrom(1002L, "./testdata/deps2.json");
    assertEquals(27, d.getDepartures().size());

    Departure departure = d.getDepartures().get(0);
    assertEquals("Tomteboda", departure.getDestination());
    assertEquals("69", departure.getLineNumber());
    assertEquals("Centralen", departure.getStopAreaName());
    assertEquals(VariableValues.getCurrentScoreFor(Variable.BUS_COLOR_RED), departure.getColor());
    assertEquals(TrafficType.BUS, departure.getTrafficType());
    Clock.setTimeForTest(timeLong - 60*1000);
    assertEquals(1, departure.getTickedMinutes(d.getCreateTime()));
    Clock.setTimeForTest(timeLong - 120*1000);
    assertEquals("2 min", departure.getMinutes(d.getCreateTime(), false));
    assertTrue(departure.isRealTime());

    departure = d.getDepartures().get(26);
    assertEquals("Märsta", departure.getDestination());
    assertEquals("36", departure.getLineNumber());
    assertEquals(TrafficType.TRAIN, departure.getTrafficType());
    Clock.setTimeForTest(timeLong);
    assertEquals(10, departure.getTickedMinutes(d.getCreateTime()));
    assertFalse(departure.isRealTime());
  }
   
}
