package se.locutus.testing.integration;


import static org.junit.Assert.assertEquals;

import org.json.JSONException;
import org.junit.Test;

import se.locutus.departuredata.Departure;
import se.locutus.departuredata.MetroDeparturesJSON;
import se.locutus.util.Debug;

public class DataFetcherTests {

  @Test
  public void testSimpleLoad() throws JSONException {
    Debug.enable();
    MetroDeparturesJSON dp = new MetroDeparturesJSON(9204L);
    for (Departure d : dp.getDepartures()) {
      System.out.println(d.toString());
    }
    assertEquals(2, dp.getDepartures().size());
  }
}
