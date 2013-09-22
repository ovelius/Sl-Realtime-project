package se.locutus.testing;

import static org.junit.Assert.*;

import java.io.File;

import org.junit.Test;

import se.locutus.connection.DocumentManager;
import se.locutus.db.PositionMapping;
import se.locutus.db.SQLWrapper;
import se.locutus.departuredata.MetroDepartures;
import se.locutus.util.Debug;

public class PositionMappingTest {

  private void mockNextDocumentFromFile(String fileName) {
    File sourceData = new File(fileName);
    assertTrue(sourceData.exists());
    DocumentManager.mockNextDocumentWith(sourceData);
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
    assertFalse(m.isTrafficSet());

    mockNextDocumentFromFile("./testdata/metro.XML");
    new MetroDepartures("1002");
    m = new PositionMapping(1002);
    assertEquals(3, m.getTrafficTypes());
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
    assertFalse(m.isTrafficSet());

    mockNextDocumentFromFile("./testdata/deps.XML");
    new MetroDepartures("1002");
    m = new PositionMapping(1002);
    assertEquals(1, m.getTrafficTypes());
    SQLWrapper.close();
  }
}
