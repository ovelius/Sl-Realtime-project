package se.locutus.testing;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.io.File;
import java.util.HashSet;
import java.util.Scanner;
import java.util.Set;

import org.junit.After;
import org.junit.Before;
import org.junit.Ignore;
import org.junit.Test;

import se.locutus.connection.DocumentManager;
import se.locutus.db.PositionMapping;
import se.locutus.db.SQLWrapper;
import se.locutus.db.TrafficTypes.TrafficType;
import se.locutus.departuredata.Departures;
import se.locutus.departuredata.DeparturesJSON;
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
    return new DeparturesJSON(
        sid,
        fileContents(fileName),
        TestUtil.forTest(
            PositionMapping.createForTest(sid, "test", 1.0, 1.0, 2)));
  }

  private MetroDeparturesJSON buildMetroFrom(Long sid, String fileName) throws Exception {
    return new MetroDeparturesJSON(
        sid,
        fileContents(fileName),
        TestUtil.forTest(
            PositionMapping.createForTest(sid, "test", 1.0, 1.0, 2)));
  }

  @Before 
  public void clearCache() {
    DepartureStatistics.setEnabled(false);
    SQLWrapper.setTestMode(true);
  }

  @After
  public void tearDown() {
    SQLWrapper.setTestMode(false);
    DepartureStatistics.setEnabled(true);
  }

  @Test
  public void testSetCompatibility() {
    PositionMapping m = PositionMapping.createForTest(1000, "test", 1.0, 1.0, 2);
    PositionMapping m2 = PositionMapping.createForTest(1003, "test", 1.0, 2.0, 2);
    PositionMapping m3 = PositionMapping.createForTest(1003, "test", 1.0, 2.0, 2);
    PositionMapping m4 = PositionMapping.createForTest(1002, "test", 1.0, 1.0, 2);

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
    PositionMapping m = new PositionMapping(1002);
    assertTrue(m.isInitialized());
  }

  @Test
  public void testSetMetro() throws Exception {
    Debug.enable();
    PositionMapping m = new PositionMapping(9192L);
    m.setTrafficTypeWriteThrough(0, false);
    assertEquals(0, m.getTrafficTypes());

    buildMetroFrom(9192L, "./testdata/metro.json");
    m = new PositionMapping(9192L);
    assertEquals(3, m.getTrafficTypes());
    SQLWrapper.close();
  }

  @Test
  public void testSetOtherDepartures() {
    Debug.enable();
    PositionMapping m = new PositionMapping(9002);
    m.setTrafficTypeWriteThrough(0, false);

    mockNextDocumentFromFile("./testdata/deps2.XML");
    new Departures(9002, TestUtil.forTest(m));
    m = new PositionMapping(9002);
    assertTrue(m.hasTrafficType(TrafficType.BUS));
    assertTrue(m.hasTrafficType(TrafficType.TRAIN));
    assertFalse(m.hasTrafficType(TrafficType.TRAM));
    assertFalse(m.hasTrafficType(TrafficType.METRO));
    SQLWrapper.close();
  }

  @Test
  public void testSetOtherDeparturesJson() throws Exception {
    Debug.enable();
    PositionMapping m = new PositionMapping(9002L);
    m.setTrafficTypeWriteThrough(0, false);

    buildFrom(9002L, "./testdata/deps2.json");
    m = new PositionMapping(9002);
    assertTrue(m.hasTrafficType(TrafficType.BUS));
    assertTrue(m.hasTrafficType(TrafficType.TRAIN));
    assertFalse(m.hasTrafficType(TrafficType.TRAM));
    assertFalse(m.hasTrafficType(TrafficType.METRO));
    SQLWrapper.close();
  }

  @Test
  @Ignore // Enable again with empty metro.json data.
  public void testMissingMetro() throws Exception {
    Debug.enable();
    PositionMapping m = new PositionMapping(1002);
    m.setTrafficTypeWriteThrough(0, false);
    m = new PositionMapping(1002);
    assertEquals(0, m.getTrafficTypes());

    buildMetroFrom(1002L, "./testdata/deps.json");
    m = new PositionMapping(1002);
    assertEquals(1, m.getTrafficTypes());
    SQLWrapper.close();
  }
}
