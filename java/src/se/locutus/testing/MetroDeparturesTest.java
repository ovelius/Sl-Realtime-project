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

  @Test
  public void testMetroBasics() {
    mockNextDocumentFromFile("./testdata/metro.XML");
    MetroDepartures md = new MetroDepartures("9999");
    for (Departure d : md.getDepartures()) {
        MetroDeparture dd = (MetroDeparture)d;
    	System.out.println(d.toString());
    	dd.toJSON(md.getCreateTime(), false, data);
    	System.out.println(data + "\n");
    }
    assertEquals(4, md.getDepartures().size());
    MetroDeparture md1 = (MetroDeparture) md.getDepartures().get(0);
    md1.toJSON(md.getCreateTime(), false, data);
    assertEquals("3 min", data.get("min"));
    assertEquals("19 Hagsätra  18 min,    18 Farsta strand  3:26", data.get("line2"));
    md1.toJSON(md.getCreateTime(), true, data);
    assertEquals("3m", data.get("min"));
    md1.toJSON(md.getCreateTime() - 61*1000, false, data);
    assertEquals("2 min", data.get("min"));
    assertEquals("19 Hagsätra  17 min,    18 Farsta strand  3:26", data.get("line2"));
  }

}
