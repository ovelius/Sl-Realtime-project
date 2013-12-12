package se.poochoo.testing;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import se.locutus.db.PositionMapping;
import se.locutus.db.SQLWrapper;
import se.poochoo.ProximityCalculator;
import se.poochoo.proto.Messages.SelectionDeviceData;
import se.poochoo.proto.Messages.SmartRequest;

public class ProximityCalculatorTest {

  private static final long SID = 1002;
  private static final double LAT = 58.0;
  private static final double LNG = 18.0;

  @Before
  public void setup() {
    SQLWrapper.disable();
    PositionMapping.injectMappingForTest(SID, "Bla", LNG, LAT, 0);
  }

  @After
  public void tearDown() {
    SQLWrapper.enable();
    PositionMapping.createTable();
  }

  @Test
  public void testContruction() {
    new ProximityCalculator(SmartRequest.newBuilder()
        .setDeviceData(SelectionDeviceData.newBuilder()).build());
    // TODO
  }
}
