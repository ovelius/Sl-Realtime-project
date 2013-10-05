package se.locutus.testing;

import static org.junit.Assert.*;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;

import org.junit.Before;
import org.junit.Test;

import se.locutus.connection.DocumentManager;
import se.locutus.db.PositionCache;
import se.locutus.db.SQLWrapper;
import se.locutus.departuredata.Departure;
import se.locutus.departuredata.Departures;
import se.locutus.util.Debug;
import se.locutus.util.DepartureStatistics;

public class DeparturesTest {

  private HashMap<String, Object> data = new HashMap<String, Object>();

  private void mockNextDocumentFromFile(String fileName) {
    File sourceData = new File(fileName);
    assertTrue(sourceData.exists());
    DocumentManager.mockNextDocumentWith(sourceData);
  }
  @Before
  public void setUp() {
    Debug.enable();
    SQLWrapper.disable();
    PositionCache.disable();
    DepartureStatistics.setEnabled(false);
  }
  @Test
  public void testBasic() {
    mockNextDocumentFromFile("./testdata/deps.XML");

    Departures departures = new Departures("1002");
    assertEquals(2, departures.getDepartures().size());

    Departure departure = departures.getDepartures().get(0);
    assertEquals("Sofia", departure.getDestination());
    assertEquals("66", departure.getLineNumber());
    assertEquals(1323557508000L, departure.getExpectedTime());
    assertEquals(false, departure.isRealTime());
    assertTrue(departures.hasExpired((String[])null));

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

    departures.getDepartures().get(1)
        .putLine1(data, departures.getCreateTime(),
              System.currentTimeMillis(), false, 120, null);
    System.out.println(data.toString());
    assertEquals(data.get("line1"), "59 Norra Hammarbyhamnen");
    assertEquals(data.get("min"), "13 min");

    data.clear();
    departures.getAllDeparturesJSON(data, true);
    System.out.println(data.toString());
    assertEquals(1, data.size());
    assertTrue(data.containsKey("allDep"));


    @SuppressWarnings("unchecked")
    ArrayList<String> allDep = (ArrayList<String>)data.get("allDep");
    assertEquals("'66 Sofia'", allDep.get(1));
    assertEquals("'59 Norra Hammarbyhamnen'", allDep.get(0));
  }

  @Test
  public void testBasic2() {
    mockNextDocumentFromFile("./testdata/deps2.XML");

    Departures departures = new Departures("1002");
    HashMap<String, Departure> mappedDepartures = 
        new HashMap<String, Departure>();
    for (Departure d : departures.getDepartures()) {
      System.out.println(d.toString());
      String key = d.getLineNumber() + " " + d.getDestination();
      if (!mappedDepartures.containsKey(key)) {
        mappedDepartures.put(key, d);
      }
    }
    assertEquals(44, departures.getDepartures().size());

    assertTrue(mappedDepartures.get("69 Blockhusudden").isRealTime());
    String[] selected = new String[] {"69 Blockhusudden"};

    Departures.FILTER_EXPIRED_DEPARTURES = false;
    departures.getJSON(selected, false, data, 120, null);
    System.out.println(data.toString());
    assertEquals("3 min", data.get("min"));
    assertEquals("69 Blockhusudden", data.get("line1"));
  }

}
