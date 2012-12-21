package se.locutus.testing;

import static org.junit.Assert.*;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;

import org.junit.Test;

import se.locutus.connection.DocumentManager;
import se.locutus.departuredata.Departure;
import se.locutus.departuredata.Departures;
import se.locutus.util.Debug;

public class DeparturesTest {

  private HashMap<String, Object> data = new HashMap<String, Object>();

  private void mockNextDocumentFromFile(String fileName) {
    File sourceData = new File(fileName);
    assertTrue(sourceData.exists());
    DocumentManager.mockNextDocumentWith(sourceData);
  }
  @Test
  public void testBasic() {
    Debug.enable();
    mockNextDocumentFromFile("./testdata/deps.XML");

    Departures departures = new Departures("1002");
    assertEquals(2, departures.getDepartures().size());

    Departure departure = departures.getDepartures().get(0);
    assertEquals("Sofia", departure.getDestination());
    assertEquals("66", departure.getLineNumber());
    assertEquals(1323557508000L, departure.getExpectedTime());
    assertEquals(false, departure.isRealTime());
    assertTrue(departures.hasExpired(null));

    assertEquals(departure.getDisplayTime(),
        departure.getMinutes(departures.getCreateTime(), false));

    departure.putLine1(data, departures.getCreateTime(),
        System.currentTimeMillis(), false, 120, null);
    System.out.println(data.toString());
    assertEquals(data.get("line1"), "66 Sofia");
    assertEquals(data.get("min"), "0 min");

    departure.putLine1(data, departures.getCreateTime(),
        System.currentTimeMillis(), true, 120, null);
    System.out.println(data.toString());
    assertEquals(data.get("line1"), "Sofia");
    assertEquals(data.get("min"), "0m");

    data.clear();
    departures.getJSON(null, false, data, 120, null, true);
    System.out.println(data.toString());
    assertEquals(2, data.size());

    ArrayList<String> allDep = (ArrayList<String>)data.get("allDep");
    assertEquals("'66 Sofia'", allDep.get(0));
    assertEquals("'59 Norra Hammarbyhamnen'", allDep.get(1));
  }

}
