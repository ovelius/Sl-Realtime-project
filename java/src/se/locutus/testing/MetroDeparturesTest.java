package se.locutus.testing;

import static org.junit.Assert.*;

import java.io.File;
import java.util.HashMap;

import org.junit.Before;
import org.junit.Test;

import se.locutus.connection.DocumentManager;
import se.locutus.db.SQLWrapper;
import se.locutus.db.PositionCache;
import se.locutus.departuredata.Departure;
import se.locutus.departuredata.Departures;
import se.locutus.departuredata.MetroDeparture;
import se.locutus.departuredata.MetroDepartures;
import se.locutus.util.Debug;

public class MetroDeparturesTest {

  private HashMap<String, Object> data = new HashMap<String, Object>();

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
  
  private void printDeparture(Departures dp) {
    for (Departure d : dp.getDepartures()) {
      MetroDeparture dd = (MetroDeparture)d;
      System.out.println(d.toString());
      dd.toJSON(dp.getCreateTime(), false, data);
      System.out.println(data + "\n");
    }
  }

  @Test
  public void testMetroBasics() {
    mockNextDocumentFromFile("./testdata/metro.XML");
    MetroDepartures md = new MetroDepartures("9999");
    printDeparture(md);
    assertEquals(4, md.getDepartures().size());
    MetroDeparture md1 = (MetroDeparture) md.getDepartures().get(0);

    md1.toJSON(md.getCreateTime(), false, data);
    assertEquals("3 min", data.get("min"));
    assertEquals("18 Farsta strand", data.get("line1"));
    assertEquals("19 Hagsätra  18 min,    18 Farsta strand  3:26", data.get("line2"));

    md1.toJSON(md.getCreateTime(), true, data);
    assertEquals("3m", data.get("min"));
    assertEquals("Farsta strand", data.get("line1"));
    assertEquals("Hagsätra  18m,    Farsta strand  3:26", data.get("line2"));

    md1.toJSON(md.getCreateTime() - 61*1000, false, data);
    assertEquals("2 min", data.get("min"));
    assertEquals("19 Hagsätra  17 min,    18 Farsta strand  3:26", data.get("line2"));

    md1 = (MetroDeparture) md.getDepartures().get(1);
    md1.toJSON(md.getCreateTime() - 61*1000, false, data);
    assertEquals("10 min.", data.get("min"));
    assertEquals("19 Alvik", data.get("line1"));
    assertEquals("18 Hässelby str.  25 min,    19 Alvik  3:34", data.get("line2"));
  }

  @Test
  public void testMetroTimes() {
    mockNextDocumentFromFile("./testdata/metro2.XML");
    MetroDepartures md = new MetroDepartures("9999");
    printDeparture(md);
    assertEquals(2, md.getDepartures().size());
    MetroDeparture md1 = (MetroDeparture) md.getDepartures().get(0);

    md1.toJSON(md.getCreateTime(), false, data);
    assertEquals("05:00", data.get("min"));
    assertEquals("18 Kungsträdg.", data.get("line1"));
    assertEquals("19 Hagsätra  05:30,    18 Farsta strand  05:45", data.get("line2"));

    md1.toJSON(md.getCreateTime(), true, data);
    assertEquals("05:00", data.get("min"));
    assertEquals("Kungsträdg.", data.get("line1"));
    assertEquals("Hagsätra  05:30,    Farsta strand  05:45", data.get("line2"));
  }

  @Test
  public void testMetroShortTrain() {
    mockNextDocumentFromFile("./testdata/metro3.XML");
    MetroDepartures md = new MetroDepartures("9999");
    printDeparture(md);
    assertEquals(2, md.getDepartures().size());
    MetroDeparture md1 = (MetroDeparture) md.getDepartures().get(0);

    md1.toJSON(md.getCreateTime(), false, data);
    assertEquals("", data.get("min"));
    assertEquals("11  Kungsträdg.", data.get("line1"));
    assertEquals("Korta tåg, vänligen gå mot mitten av plattformen. Short trains, please continue to the middle of the platform.",
        data.get("line2"));

    md1.toJSON(md.getCreateTime(), true, data);
    assertEquals("", data.get("min"));
    assertEquals("Kungsträdg.", data.get("line1"));
    assertEquals("Korta tåg, vänligen gå mot mitten av plattformen. Short trains, please continue to the middle of the platform.",
        data.get("line2"));
  }
}
