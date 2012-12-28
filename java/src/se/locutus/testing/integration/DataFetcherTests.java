package se.locutus.testing.integration;


import static org.junit.Assert.assertEquals;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import se.locutus.departuredata.Departure;
import se.locutus.departuredata.MetroDepartures;
import se.locutus.util.Debug;

public class DataFetcherTests {

  @Before
  public void setUp() throws Exception {
  }

  @After
  public void tearDown() throws Exception {
  }

  @Test
  public void testSimpleLoad() {
	Debug.enable();
    MetroDepartures dp = new MetroDepartures("9204");
    for (Departure d : dp.getDepartures()) {
      System.out.println(d.toString());
    }
    assertEquals(2, dp.getDepartures().size());
  }
}
