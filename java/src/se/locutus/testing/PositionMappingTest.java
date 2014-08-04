package se.locutus.testing;

import static org.junit.Assert.*;

import java.io.File;
import java.util.HashSet;
import java.util.Scanner;
import java.util.Set;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import se.locutus.connection.DocumentManager;
import se.locutus.db.PositionQuery;
import se.locutus.db.PositionMapping;
import se.locutus.db.SQLWrapper;
import se.locutus.db.TrafficTypes.TrafficType;
import se.locutus.departuredata.Departures;
import se.locutus.departuredata.DeparturesJSON;
import se.locutus.departuredata.MetroDepartures;
import se.locutus.departuredata.MetroDeparturesJSON;
import se.locutus.util.Debug;
import se.locutus.util.DepartureStatistics;

public class PositionMappingTest {

  @SuppressWarnings("resource")
  private String fileContents(String fileName) throws Exception {
    File f = new File(fileName);
    assertTrue(f.exists());
    return new Scanner(f, "UTF-8").useDelimiter("\\Z").next();
  }

  private void mockNextDocumentFromFile(String fileName) {
    File sourceData = new File(fileName);
    assertTrue(sourceData.exists());
    DocumentManager.mockNextDocumentWith(sourceData);
  }

  private DeparturesJSON buildFrom(Long sid, String fileName) throws Exception {
    return new DeparturesJSON(sid, fileContents(fileName));
  }

  @Before 
  public void clearCache() {
    DepartureStatistics.setEnabled(false);
    PositionQuery.enable();
    SQLWrapper.testModeOn();
    PositionQuery.clear();
  }

  @After
  public void tearDown() {
    DepartureStatistics.setEnabled(true);
  }

  @Test
  public void testSetCompatibility() {
    SQLWrapper.testModeOn();
    PositionMapping m = PositionMapping.injectMappingForTest(1000, "test", 1.0, 1.0, 2);
    PositionMapping m2 = PositionMapping.injectMappingForTest(1003, "test", 1.0, 2.0, 2);
    PositionMapping m3 = PositionMapping.injectMappingForTest(1003, "test", 1.0, 2.0, 2);
    PositionMapping m4 = PositionMapping.injectMappingForTest(1002, "test", 1.0, 1.0, 2);

    assertEquals(m, m4);
    assertEquals(m2, m3);
    Set<PositionMapping> set = new HashSet<PositionMapping>();

    set.add(m);
    set.add(m4);
    assertEquals(1, set.size());

    assertFalse(set.contains(m2));
    assertTrue(set.contains(m));
    assertTrue(set.contains(m4));

    set.add(m3);
    assertEquals(2, set.size());
    set.add(m2);
    assertEquals(2, set.size());
  }

  @Test
  public void testLoadFromTestDatabase() {
    SQLWrapper.testModeOn();
    PositionMapping m = new PositionMapping(1002);
    assertTrue(m.isInitialized());
  }

  @Test
  public void testSetMetro() {
    SQLWrapper.testModeOn();
    Debug.enable();
    PositionMapping m = new PositionMapping(1002);
    m.setTrafficTypeWriteThrough(0, false);
    assertFalse(m.hasTrafficType(TrafficType.METRO_CHECKED));

    mockNextDocumentFromFile("./testdata/metro.XML");
    new MetroDepartures(1002);
    m = new PositionMapping(1002);
    assertEquals(3, m.getTrafficTypes());
    SQLWrapper.close();
  }

  @Test
  public void testSetOtherDepartures() {
    SQLWrapper.testModeOn();
    Debug.enable();
    PositionMapping m = new PositionMapping(9002);
    m.setTrafficTypeWriteThrough(0, false);

    mockNextDocumentFromFile("./testdata/deps2.XML");
    new Departures(9002);
    m = new PositionMapping(9002);
    assertTrue(m.hasTrafficType(TrafficType.BUS));
    assertTrue(m.hasTrafficType(TrafficType.TRAIN));
    assertFalse(m.hasTrafficType(TrafficType.TRAM));
    assertFalse(m.hasTrafficType(TrafficType.METRO));
    SQLWrapper.close();
  }

  @Test
  public void testSetOtherDeparturesJson() throws Exception {
    SQLWrapper.testModeOn();
    Debug.enable();
    PositionMapping m = new PositionMapping(9002L);
    m.setTrafficTypeWriteThrough(0, false);

   // mockNextDocumentFromFile("./testdata/deps2.XML");
    buildFrom(9002L, "./testdata/deps2.json");
  //  new Departures(9002);
    m = new PositionMapping(9002);
    assertTrue(m.hasTrafficType(TrafficType.BUS));
    assertTrue(m.hasTrafficType(TrafficType.TRAIN));
    assertFalse(m.hasTrafficType(TrafficType.TRAM));
    assertFalse(m.hasTrafficType(TrafficType.METRO));
    SQLWrapper.close();
  }

  @Test
  public void testMissingMetro() {
    SQLWrapper.testModeOn();
    Debug.enable();
    PositionMapping m = new PositionMapping(1002);
    m.setTrafficTypeWriteThrough(0, false);
    m = new PositionMapping(1002);
    assertEquals(0, m.getTrafficTypes());
    assertFalse(m.hasTrafficType(TrafficType.METRO_CHECKED));

    mockNextDocumentFromFile("./testdata/deps.XML");
    new MetroDepartures(1002);
    m = new PositionMapping(1002);
    assertEquals(1, m.getTrafficTypes());
    SQLWrapper.close();
  }
}
