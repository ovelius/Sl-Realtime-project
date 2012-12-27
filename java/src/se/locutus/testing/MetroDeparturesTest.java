package se.locutus.testing;

import static org.junit.Assert.*;

import java.io.File;

import org.junit.Before;
import org.junit.Test;

import se.locutus.connection.DocumentManager;
import se.locutus.db.SQLWrapper;
import se.locutus.db.PositionCache;
import se.locutus.departuredata.MetroDepartures;
import se.locutus.util.Debug;

public class MetroDeparturesTest {

  @Before
  public void setUp() {
    Debug.enable();
    PositionCache.disable();
    SQLWrapper.disable();
  }

  private void mockNextDocumentFromFile(String fileName) {
    File sourceData = new File(fileName);
    assertTrue(sourceData.exists());
    DocumentManager.mockNextDocumentWith(sourceData);
  }

  @Test
  public void testMetroBasics() {
    mockNextDocumentFromFile("./testdata/metro.XML");
    MetroDepartures md = new MetroDepartures("9999");
    assertEquals(4, md.getDepartures().size());
  }

}
