package se.locutus.testing;

import static org.junit.Assert.assertTrue;

import java.util.ArrayList;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import se.locutus.db.PosCalc;
import se.locutus.db.PositionMapping;
import se.locutus.db.PositionQuery;
import se.locutus.testing.util.PooChooTestModule;
import se.locutus.testing.util.TestUtil;
import se.locutus.util.Debug;

import com.google.guiceberry.junit4.GuiceBerryRule;
import com.google.inject.Inject;

public class PositionTests {
  @Rule
  public final GuiceBerryRule guiceBerry =
      new GuiceBerryRule(PooChooTestModule.class);

  @Inject
  private PositionQuery positionQuery;
  
  @Before
  public void setup() throws Exception {
    TestUtil.clearDbAndPutTestMappings();
  }

  @Test
  public void testLookupByPosition() {
    double lat = 59.331061;
    double lng = 18.057773;
    ArrayList<PositionMapping> stops = positionQuery.findByCoordinates(lat, lng, 0.0f);
    assertTrue(stops.size() > 0);
    for (PositionMapping p : stops) {
      // System.out.println(p.toString()+ " dst:" +p.getRealDistance(lat, lng));
    }
    // System.out.println("\n\nSecond sorting:");

    ArrayList<PositionMapping> sorted = PosCalc.sortToNearest(lat, lng, stops, 200.0f, false);
    for (PositionMapping p : sorted) {
      // System.out.println(p.toString()+ " dst:" +p.getRealDistance(lat, lng));
    }
  }
}
