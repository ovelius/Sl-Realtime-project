package se.poochoo.testing;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import se.locutus.PositionMappingProvider;
import se.locutus.db.PositionCache;
import se.locutus.db.PositionMapping;
import se.locutus.db.SQLWrapper;
import se.locutus.testing.MockHttpServletRequest;
import se.locutus.testing.util.PooChooTestModule;
import se.poochoo.ProximityCalculator;
import se.poochoo.RequestDistanceCache;
import se.poochoo.proto.Messages.DataSelector;
import se.poochoo.proto.Messages.ListItem;
import se.poochoo.proto.Messages.ListItem.ProximityAssessment;
import se.poochoo.proto.Messages.SelectionDeviceData;
import se.poochoo.proto.Messages.SelectionDeviceData.Position;
import se.poochoo.proto.Messages.SmartListData;
import se.poochoo.proto.Messages.SmartRequest;

import com.google.guiceberry.junit4.GuiceBerryRule;
import com.google.inject.Inject;
import com.google.inject.Provider;

public class ProximityCalculatorTest {
  @Rule
  public final GuiceBerryRule guiceBerry =
      new GuiceBerryRule(PooChooTestModule.class);
  
  // private static final double DIFF_111M = 0.001;
  private static final double DIFF_1111M = 0.01;
  // private static final double DIFF_3342M = 0.03;
  private static final int SID = 1002;
  private static final double LAT = 59.2924975;
  private static final double LNG = 17.9415941;

  @Inject
  private PositionCache positionCache;
  @Inject
  private Provider<RequestDistanceCache> requestDistanceCache;
  @Inject
  private MockHttpServletRequest request;
  @Inject
  private PositionMappingProvider positionMappingProvider;

  private final SmartListData.Builder builder = SmartListData.newBuilder()
      .setSelector(DataSelector.newBuilder()
          .setSid(SID))
      .setDisplayItem(ListItem.newBuilder()
          .setSecondsLeft(100));

  @Before
  public void setup() {
    SQLWrapper.setDisabled(true);
    positionCache.put(SID, PositionMapping.createForTest(SID, "Bla", LNG, LAT, 0));
  }

  private ProximityCalculator forRequest(SmartRequest request) {
    this.request.setRequest(request);
    return new ProximityCalculator(requestDistanceCache.get());
  }

  @After
  public void tearDown() {
    SQLWrapper.setDisabled(false);
  }

  private Position position(double lat, double lng, int accuracy) {
    return Position.newBuilder().setAccuracy(accuracy).setLat(lat).setLng(lng).build();
  }

  private void assertFilledWith(Position position,
      ProximityAssessment proximity) {
    assertFilledWith(100, position, proximity);
  }

  private void assertFilledWith(int secondsLeft, Position position,
      ProximityAssessment proximity) {
    builder.getDisplayItemBuilder().setSecondsLeft(secondsLeft);
    ProximityCalculator calculator = forRequest(SmartRequest.newBuilder()
        .setDeviceData(SelectionDeviceData.newBuilder()
            .setPosition(position)).build());
    builder.getDisplayItemBuilder().clearProximityAssessment();
    calculator.attachProximityDataToItem(builder);
    if (proximity != null) {
      float distance = positionMappingProvider.getForSid(SID).getRealDistance(
          position.getLat(), position.getLng());
      float speed = distance / builder.getDisplayItem().getSecondsLeft();
      assertEquals(
          String.format("Failed! Distance: %s, required speed: %s", distance, speed),
          proximity,
          builder.getDisplayItem().getProximityAssessment());
    } else {
      assertFalse(builder.getDisplayItem().hasProximityAssessment());
    }
  }

  @Test
  public void testAccuracy() {
    assertFilledWith(position(LAT, LNG, 100), ProximityAssessment.RELAXED);
    assertFilledWith(position(LAT, LNG, 1000), ProximityAssessment.UNKNOWN);
  }

  @Test
  public void testWithTime() {
    // You can't run 1100M in 2 minutes.
    assertFilledWith(2*60, position(LAT + DIFF_1111M, LNG, 100), ProximityAssessment.IMPOSSIBLE);
    // But maybe you can do it in 6 minutes.
    assertFilledWith(6*60, position(LAT + DIFF_1111M, LNG, 20), ProximityAssessment.RUN_FOR_IT);
    // User should start moving.
    assertFilledWith(12*60, position(LAT + DIFF_1111M, LNG, 20), ProximityAssessment.MOVE_YOUR_ASS);
    // User should start moving.
    assertFilledWith(13*60, position(LAT + DIFF_1111M, LNG, 20), ProximityAssessment.MOVE_YOUR_ASS);
    assertFilledWith(16*60, position(LAT + DIFF_1111M, LNG, 20), ProximityAssessment.MOVE_YOUR_ASS);
    // User can wait a bit longer.
    assertFilledWith(20*60, position(LAT + DIFF_1111M, LNG, 20), ProximityAssessment.STAY_PUT);
  }
}
