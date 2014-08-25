package se.poochoo.testing;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.text.ParseException;
import java.util.List;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import se.locutus.testing.util.TestClock;
import se.locutus.testing.util.TestDataLoader;
import se.locutus.testing.util.TestUtil;
import se.locutus.util.Clock;
import se.locutus.util.Debug;
import se.poochoo.SmartRequestHandler;
import se.poochoo.VariableValues;
import se.poochoo.VariableValues.Variable;
import se.poochoo.proto.Messages.DataSelector;
import se.poochoo.proto.Messages.ListItem;
import se.poochoo.proto.Messages.ListItem.TrafficType;
import se.poochoo.proto.Messages.SelectionDeviceData;
import se.poochoo.proto.Messages.SelectionDeviceData.Position;
import se.poochoo.proto.Messages.SelectionUserData;
import se.poochoo.proto.Messages.SmartListData;
import se.poochoo.proto.Messages.SmartRequest;
import se.poochoo.proto.Messages.SmartRequestHeader;
import se.poochoo.proto.Messages.SmartResponse;
import se.poochoo.proto.Messages.StopDataSelector;

import com.google.inject.Inject;

public class PooChooRankingTest {
  @Inject
  private SmartRequestHandler handler;
  @Inject
  private TestClock clock;
  @Inject
  private TestDataLoader loader;

  // Nowhere near our regular stops.
  private final double LAT = 29.327585;
  private final double LNG = -18.064957;

  private SmartRequest.Builder buildStandardSmartRequest() {
    SmartRequest.Builder builder = SmartRequest.newBuilder()
        .setRequestHeader(SmartRequestHeader.newBuilder()
            .setApi(999)
            .setId(2));
    return builder;
  }

  @Before
  public void setup() throws ParseException {
    TestUtil.createTestInjector(this);
    Debug.enable();
  }

  @After
  public void tearDown() {
    Debug.disable();
  }

  @Test 
  public void testPromotion() throws ParseException {
    loader.addResponseFile("./testdata/realtimedepartures9302.json");

    SmartRequest.Builder request = buildStandardSmartRequest();
    request.setDeviceData(SelectionDeviceData.getDefaultInstance())
       //.setDebug(true) TODO
       .setUserSelection(SelectionUserData.newBuilder()
           // Will be deduped.
           .addPromotions(StopDataSelector.newBuilder().setSid(9302))
           .addPromotions(StopDataSelector.newBuilder().setSid(9302))
           .addPromotions(StopDataSelector.newBuilder().setSid(9302)));

    SmartResponse response = handler.handle(request.build());
    assertNotNull(response);
    System.err.println(response.toString());

    List<SmartListData> responseItems = response.getListDataList();
    assertTrue(responseItems.size() > 0);
    assertEquals(
        ListItem.newBuilder()
            .setDepartureTime("1 min")
            .setDepartureName("66 Sofia")
            .setStopName("Medborgarplatsen")
            .setDepartureColor(VariableValues.getCurrentScoreFor(Variable.BUS_COLOR_RED))
            .setRealtime(false)
            .setTrafficType(TrafficType.BUS)
            .setSecondsLeft(108)
            .build(),
        responseItems.get(0).getDisplayItem());
    assertEquals(
        ListItem.newBuilder()
            .setDepartureTime("15 min")
            .setDepartureName("59 Norra Hammarbyhamnen")
            .setStopName("Medborgarplatsen")
            .setRealtime(false)
            .setDepartureColor(VariableValues.getCurrentScoreFor(Variable.BUS_COLOR_RED))
            .setTrafficType(TrafficType.BUS)
            .setSecondsLeft(15*60)
            .build(),
        responseItems.get(1).getDisplayItem());
    Clock.reset();
  }

  @Test
  public void testPromotionCutoffByDistance() {
    loader.addResponseFile("./testdata/realtimedepartures9302.json");
    SmartRequest.Builder request = buildStandardSmartRequest();
    request.setDeviceData(SelectionDeviceData.newBuilder()
       .setPosition(Position.newBuilder()
           .setLat(LAT)
           .setLng(LNG)))
       .setUserSelection(SelectionUserData.newBuilder()
           .addPromotions(StopDataSelector.newBuilder().setSid(1001))
           .addPromotions(StopDataSelector.newBuilder().setSid(1000)));

    SmartResponse response = handler.handle(request.build());
    assertNotNull(response);
    System.err.println(response.toString());
    List<SmartListData> responseItems = response.getListDataList();
    assertTrue(responseItems.size() > 0);
  }

  @Test 
  public void testExplicitSelection() {
    loader.addResponseFile("./testdata/realtimedepartures9302.json");

    SmartRequest.Builder request = buildStandardSmartRequest();
       request.setDeviceData(SelectionDeviceData.getDefaultInstance())
       //.setDebug(true) TODO
       .addExplicitSelector(DataSelector.newBuilder()
           .setSid(1000)
           .setResourceHash(1879432576));

    SmartResponse response = handler.handle(request.build());
    assertNotNull(response);
    System.err.println(response.toString());

    List<SmartListData> responseItems = response.getListDataList();
    assertTrue(responseItems.size() > 0);
    assertEquals(
        ListItem.newBuilder()
            .setDepartureTime("15 min")
            .setDepartureName("59 Norra Hammarbyhamnen")
            .setStopName("Medborgarplatsen")
            .setRealtime(false)
            .setTrafficType(TrafficType.BUS)
            .setDepartureColor(VariableValues.getCurrentScoreFor(Variable.BUS_COLOR_RED))
            .setSecondsLeft(15 * 60)
            .build(),
        responseItems.get(0).getDisplayItem());
  }
}
