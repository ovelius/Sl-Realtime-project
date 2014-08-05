package se.locutus.testing;

import static org.junit.Assert.assertTrue;

import java.io.File;

import org.junit.Before;
import org.junit.Test;

import se.locutus.connection.DocumentManager;
import se.locutus.db.PositionQuery;
import se.locutus.db.SQLWrapper;
import se.locutus.departuredata.Departures;
import se.locutus.util.Debug;
import se.locutus.util.DepartureStatistics;

public class DepartureStatisticsTest {

  private void mockNextDocumentFromFile(String fileName) {
    File sourceData = new File(fileName);
    assertTrue(sourceData.exists());
    DocumentManager.mockNextDocumentWith(sourceData);
  }

  @Before
  public void setUp() {
    Debug.enable();
    SQLWrapper.setTestMode(true);
  }

  @Test
  public void testCollectDelays() {
  //  DepartureStatistics.createTable();
 //   mockNextDocumentFromFile("./testdata/deps2.XML");
 //   Departures departures = new Departures("1002");
   // DepartureStatistics.clearAllForTest();
  //  DepartureStatistics.forceFlushForTest();
  }
}
