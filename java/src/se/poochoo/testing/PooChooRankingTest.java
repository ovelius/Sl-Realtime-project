package se.poochoo.testing;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.io.File;
import java.text.ParseException;
import java.util.List;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import se.locutus.connection.DocumentManager;
import se.locutus.db.PositionMapping;
import se.locutus.db.PositionQuery;
import se.locutus.db.SQLWrapper;
import se.locutus.departuredata.Departure;
import se.locutus.testing.TestUtil;
import se.locutus.util.Clock;
import se.locutus.util.Debug;
import se.locutus.util.DepartureStatistics;
import se.poochoo.PooChooModule;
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

import com.google.inject.AbstractModule;
import com.google.inject.Guice;

public class PooChooRankingTest {

  private SmartRequestHandler handler;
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

  private void mockNextDocumentFromFile(String fileName) {
    File sourceData = new File(fileName);
    assertTrue(sourceData.exists());
    DocumentManager.mockNextDocumentWith(sourceData);
  }

  @Before
  public void setup() throws ParseException {
    Debug.enable();
    String mockTime = "2011-12-10T23:50:00";
    long currentTime = Departure.TIMESTAMP.parse(mockTime).getTime();
    Clock.setTimeForTest(currentTime);
    handler = Guice.createInjector(new AbstractModule() {
      @Override
      protected void configure() {
        install(new PooChooModule());
       // bind(DepartureFetcher.class).toInstance(new TestUtil.TestFetcher());
        bind(PositionQuery.class).toInstance(TestUtil.forTest(
            PositionMapping.createForTest(1000, "TestStop1", 19.2, 18.0, 1),
            PositionMapping.createForTest(1001, "TestStop2", LNG, LAT, 1)));

      }
    }).getInstance(SmartRequestHandler.class);
    DepartureStatistics.setEnabled(false);
    SQLWrapper.disable();
  }

  @After
  public void tearDown() {
    Clock.reset();
    SQLWrapper.enable();
  }

  @Test 
  public void testPromotion() throws ParseException {
    mockNextDocumentFromFile("./testdata/deps.XML");

    SmartRequest.Builder request = buildStandardSmartRequest();
    request.setDeviceData(SelectionDeviceData.getDefaultInstance())
       //.setDebug(true) TODO
       .setUserSelection(SelectionUserData.newBuilder()
           // Will be deduped.
           .addPromotions(StopDataSelector.newBuilder().setSid(1000))
           .addPromotions(StopDataSelector.newBuilder().setSid(1000))
           .addPromotions(StopDataSelector.newBuilder().setSid(1000)));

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
    mockNextDocumentFromFile("./testdata/deps2.XML");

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
    mockNextDocumentFromFile("./testdata/deps.XML");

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

  @Test 
  public void testExplicitSelectionWithNewTimeFormat() {
    mockNextDocumentFromFile("./testdata/deps.XML");
    VariableValues.setEnabledState(Variable.USE_MIXED_TIMES, true);

    SmartRequest.Builder request = buildStandardSmartRequest();
       request.setDeviceData(SelectionDeviceData.getDefaultInstance())
       .addExplicitSelector(DataSelector.newBuilder()
           .setSid(1000)
           .setResourceHash(1879432576)); // 59 Norra Hammarbyhamnen

    SmartResponse response = handler.handle(request.build());
    assertNotNull(response);
    System.err.println(response.toString());

    List<SmartListData> responseItems = response.getListDataList();
    assertTrue(responseItems.size() > 0);
    assertEquals(
        ListItem.newBuilder()
            .setDepartureTime("15 min (00:05)")
            .setDepartureName("59 Norra Hammarbyhamnen")
            .setStopName("Medborgarplatsen")
            .setRealtime(false)
            .setDepartureColor(VariableValues.getCurrentScoreFor(Variable.BUS_COLOR_RED))
            .setTrafficType(TrafficType.BUS)
            .setSecondsLeft(15 * 60)
            .build(),
        responseItems.get(0).getDisplayItem());
    VariableValues.setEnabledState(Variable.USE_MIXED_TIMES, false);
  }

}
