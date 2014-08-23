package se.locutus.testing;

import static org.junit.Assert.assertTrue;

import java.util.ArrayList;

import org.junit.Test;

import se.locutus.db.PosCalc;
import se.locutus.db.PositionCache;
import se.locutus.db.PositionMapping;
import se.locutus.db.PositionQuery;
import se.locutus.db.SQLWrapper;
import se.locutus.util.Debug;

public class PositionTests {

  @Test
  public void testLookupByPosition() {
    double lat = 59.331061;
    double lng = 18.057773;
    Debug.enable();
//    SQLWrapper.setTestMode(true);
    ArrayList<PositionMapping> stops = 
        new PositionQuery(new PositionCache(), new SQLWrapper())
        .findByCoordinates(lat, lng, 0.0f);
    assertTrue(stops.size() > 0);
    for (PositionMapping p : stops) {
      System.out.println(p.toString()+ " dst:" +p.getRealDistance(lat, lng));
    }
    System.out.println("\n\nSecond sorting:");

    ArrayList<PositionMapping> sorted = PosCalc.sortToNearest(lat, lng, stops, 200.0f, false);
    for (PositionMapping p : sorted) {
      System.out.println(p.toString()+ " dst:" +p.getRealDistance(lat, lng));
    }
  }

}
