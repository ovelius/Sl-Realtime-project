package se.locutus.testing;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.io.File;
import java.util.Map;
import java.util.Scanner;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import com.google.common.collect.ImmutableMap;
import com.google.common.collect.Maps;

import se.locutus.SynchronousDataFetcher;
import se.locutus.connection.DocumentManager;
import se.locutus.db.PositionMapping;
import se.locutus.db.SQLWrapper;
import se.locutus.departuredata.Departure;
import se.locutus.departuredata.MetroDeparture;
import se.locutus.departuredata.MetroDepartures;
import se.locutus.departuredata.MetroDeparturesJSON;
import se.locutus.util.Clock;
import se.locutus.util.Debug;
import se.poochoo.VariableValues;
import se.poochoo.VariableValues.Variable;

public class MetroDeparturesJSONTest {

  private static final long SID = 1002;

  @SuppressWarnings("resource")
  private String fileContents(String fileName) throws Exception {
    File f = new File(fileName);
    assertTrue(f.exists());
    return new Scanner(f, "UTF-8").useDelimiter("\\Z").next();
  }

  @Before
  public void setup() {
    SQLWrapper.disable();
  }

  @After
  public void tearDown() {
    Clock.reset();
  }

  private void mockNextDataFromFile(String fileName) throws Exception {
    File sourceData = new File(fileName);
    assertTrue(sourceData.exists());
    DocumentManager.mockDataFetchWith(fileContents(fileName));
  }

  private MetroDeparturesJSON buildFrom(Long sid, String fileName) throws Exception {
    PositionMapping.injectMappingForTest(sid, "test", 1.0, 1.0, 2);
    return new MetroDeparturesJSON(sid, fileContents(fileName));
  }

  @Test
  public void testBasicExtraction() throws Exception {
    String time = "2013-10-16T23:49:16.3054382+02:00";
    long timeLong = Departure.TIMESTAMP.parse(time).getTime();
    Clock.setTimeForTest(timeLong);

    MetroDeparturesJSON d = buildFrom(9192L, "./testdata/metro.json");
    assertEquals(4, d.getDepartures().size());

    MetroDeparture departure = (MetroDeparture) d.getDepartures().get(0);
    assertEquals("17  Skarpnäck Korttåg", departure.getDisplayRow1());
    assertEquals("Korta tåg. Gå mot mitten av plattformen. Short trains. Continue to the middle of the platform.",
        departure.getDisplayRow2());
    assertEquals("17 Skarpnäck", departure.getLine1());

    assertEquals(0, departure.getTickedMinutes(d.getCreateTime()));

    // Test some more extraction stuff.
    departure = (MetroDeparture) d.getDepartures().get(2);
    assertEquals("14  Fruängen 12 min", departure.getDisplayRow1());
    assertEquals("13 Norsborg  18 min.      14 Fruängen  00:49",
        departure.getDisplayRow2());
    assertEquals("14 Fruängen", departure.getLine1());
    assertEquals(VariableValues.getCurrentScoreFor(Variable.METRO_COLOR_RED), departure.getColor());

    assertEquals(12, departure.getTickedMinutes(d.getCreateTime()));
    Clock.setTimeForTest(timeLong + 60000);
    assertEquals(11, departure.getTickedMinutes(d.getCreateTime()));

    Map<String, Object> jsonMap = Maps.newHashMap();
    departure.toJSON(d.getCreateTime(), false, jsonMap);
    assertEquals(ImmutableMap.of(
        "min", "11 min",
        "dataAge", "0",
        "line1", "14 Fruängen",
        "line2", "13 Norsborg  17 min      14 Fruängen  00:49"), jsonMap);
  }

  @Test
  public void testMetroRecycling() throws Exception {
    SynchronousDataFetcher fetcher = SynchronousDataFetcher.getMetroInstance();
    VariableValues.loadValues();
    VariableValues.setValueForTest(Variable.USE_RECYCLED_METRO_DEPARTURES, 1);
    VariableValues.setValueForTest(Variable.USE_JSON_DEPARTURES, 1);
    Debug.enable();
    String time = "2013-10-16T23:49:16.3054382+02:00";
    long timeLong = Departure.TIMESTAMP.parse(time).getTime();
    Clock.setTimeForTest(timeLong);

    mockNextDataFromFile("./testdata/metro.json");
    PositionMapping.injectMappingForTest(9192L, "test", 1.0, 1.0, 2);

    MetroDepartures d = (MetroDepartures) fetcher.get("9192");
    assertEquals(4, d.getDepartures().size());

    MetroDeparture departure = (MetroDeparture) d.getDepartures().get(2);
    assertEquals("14  Fruängen 12 min", departure.getDisplayRow1());
    assertEquals("13 Norsborg  18 min.      14 Fruängen  00:49",
        departure.getDisplayRow2());
    assertEquals("14 Fruängen", departure.getLine1());
    
    mockNextDataFromFile("./testdata/metroLine2.json");
    d = (MetroDepartures) fetcher.get("9192");
    
    departure = (MetroDeparture) d.getDepartures().get(2);
    assertEquals("14  Fruängen 12 min", departure.getDisplayRow1());
    assertEquals("13 Norsborg  18 min.      14 Fruängen  00:49",
        departure.getDisplayRow2());
    assertEquals("14 Fruängen", departure.getLine1());

    // Not recycled - too much time has passed.
    timeLong = Departure.TIMESTAMP.parse("2013-10-16T23:59:16.3054382+02:00").getTime();
    Clock.setTimeForTest(timeLong);
    
    mockNextDataFromFile("./testdata/metroLine2.json");
    d = (MetroDepartures) fetcher.get("9192");
    
    departure = (MetroDeparture) d.getDepartures().get(2);
    assertEquals("14  Fruängen 12 min", departure.getDisplayRow1());
    assertEquals("Korta tåg. Gå mot mitten av plattformen. Short trains. Continue to the middle of the platform.",
        departure.getDisplayRow2());
    assertEquals("14 Fruängen", departure.getLine1());
    Debug.disable();
  }

  @Test
  public void testSingleExtraction() throws Exception {
    String time = "2013-10-16T23:49:16.3054382+02:00";
    long timeLong = Departure.TIMESTAMP.parse(time).getTime();
    Clock.setTimeForTest(timeLong);

    MetroDeparturesJSON d = buildFrom(9300L, "./testdata/metro2.json");
    assertEquals(1, d.getDepartures().size());

    MetroDeparture departure = (MetroDeparture) d.getDepartures().get(0);
    assertEquals("11 Kungsträdg. *", departure.getDisplayRow1());
    assertEquals("Pendeltåg: Reducerad trafik t.o.m. vecka 47. se sl.se",
        departure.getDisplayRow2());
    assertEquals("11 Kungsträdg. *", departure.getLine1());
    assertEquals(0, departure.getTickedMinutes(d.getCreateTime()));
  }
  
  @Test
  public void testBasicExtraction3() throws Exception {
    String time = "2013-10-16T23:49:16.3054382+02:00";
    long timeLong = Departure.TIMESTAMP.parse(time).getTime();
    Clock.setTimeForTest(timeLong);

    MetroDeparturesJSON d = buildFrom(9294L, "./testdata/metro3.json");
    // Some messed up data in this JSON object.
    assertEquals(3, d.getDepartures().size());
  }
}
