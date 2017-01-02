package se.poochoo.testing;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.util.List;

import org.junit.Rule;
import org.junit.Test;

import se.locutus.testing.MockHttpServletRequest;
import se.locutus.testing.util.PooChooTestModule;
import se.locutus.testing.util.TestDataLoader;
import se.poochoo.VariableValues;
import se.poochoo.VariableValues.Variable;
import se.poochoo.proto.Messages.DataSelector;
import se.poochoo.proto.Messages.ListItem;
import se.poochoo.proto.Messages.ListItem.ProximityAssessment;
import se.poochoo.proto.Messages.ListItem.TrafficType;
import se.poochoo.proto.Messages.SelectionDeviceData;
import se.poochoo.proto.Messages.SelectionDeviceData.Position;
import se.poochoo.proto.Messages.SearchQuery;
import se.poochoo.proto.Messages.SelectionUserData;
import se.poochoo.proto.Messages.SmartListData;
import se.poochoo.proto.Messages.SmartRequest;
import se.poochoo.proto.Messages.SmartRequestHeader;
import se.poochoo.proto.Messages.SmartResponse;
import se.poochoo.proto.Messages.StopDataSelector;
import se.poochoo.proto.Messages.StopInformation;

import com.google.guiceberry.junit4.GuiceBerryRule;
import com.google.inject.Inject;
import com.google.inject.Provider;
import com.google.protobuf.GeneratedMessage;

public class PooChooRankingTest {
  @Rule
  public final GuiceBerryRule guiceBerry =
      new GuiceBerryRule(PooChooTestModule.class);
  @Inject
  private Provider<GeneratedMessage> responseProvider;
  @Inject
  private TestDataLoader loader;
  @Inject
  private MockHttpServletRequest request;

  // Nowhere near our regular stops.
  private final double LAT = 29.327585;
  private final double LNG = -18.064957;
  // Nearby.
  private final double LAT_2 = 59.327585;
  private final double LNG_2 = 18.064957;

  private SmartRequest.Builder buildStandardSmartRequest() {
    SmartRequest.Builder builder = SmartRequest.newBuilder()
        .setRequestHeader(SmartRequestHeader.newBuilder()
            .setApi(999)
            .setId(2));
    return builder;
  }

  private SmartResponse getResponse(SmartRequest request) {
    this.request.setRequest(request);
    return (SmartResponse) responseProvider.get();
  }

  @Test 
  public void testPromotion() throws Exception {
    loader.addResponseFile("./testdata/realtimedepartures9302.json");

    SmartRequest.Builder request = buildStandardSmartRequest();
    request.setDeviceData(SelectionDeviceData.getDefaultInstance())
       //.setDebug(true) TODO
       .setUserSelection(SelectionUserData.newBuilder()
           // Will be deduped.
           .addPromotions(StopDataSelector.newBuilder().setSid(9302))
           .addPromotions(StopDataSelector.newBuilder().setSid(9302))
           .addPromotions(StopDataSelector.newBuilder().setSid(9302)));

    SmartResponse response = getResponse(request.build());
    assertNotNull(response);
    System.err.println(response.toString());

    List<SmartListData> responseItems = response.getListDataList();
    assertTrue(responseItems.size() > 0);
    assertEquals(
        ListItem.newBuilder()
            .setDepartureTime("1 min (01:02)")
            .setDepartureName("11 Akalla")
            .setStopName("Kista")
            .setDepartureColor(VariableValues.getCurrentScoreFor(Variable.METRO_COLOR_BLUE))
            .setRealtime(false)
            .setTrafficType(TrafficType.METRO)
            .setSecondsLeft(60)
            .build(),
        responseItems.get(0).getDisplayItem());
    assertEquals(
        ListItem.newBuilder()
            .setDepartureTime("2 min (01:03)")
            .setDepartureName("179 Sollentuna station")
            .setStopName("Kista centrum")
            .setRealtime(true)
            .setDepartureColor(VariableValues.getCurrentScoreFor(Variable.BUS_COLOR_BLUE))
            .setTrafficType(TrafficType.BUS)
            .setSecondsLeft(157)
            .build(),
        responseItems.get(1).getDisplayItem());
  }

  @Test
  public void testExplicitSelection() {
    loader.addResponseFile("./testdata/realtimedepartures9302.json");

    SmartRequest.Builder request = buildStandardSmartRequest();
       request.setDeviceData(SelectionDeviceData.newBuilder()
           .setPosition(Position.newBuilder()
               .setLat(LAT_2)
               .setLng(LNG_2)))
       //.setDebug(true) TODO
       .addExplicitSelector(DataSelector.newBuilder()
           .setSid(9302)
           .setResourceHash("179 Sollentuna station".hashCode()));

    SmartResponse response = getResponse(request.build());
    assertNotNull(response);
    System.err.println(response.toString());

    List<SmartListData> responseItems = response.getListDataList();
    assertTrue(responseItems.size() > 0);
    assertEquals(
        ListItem.newBuilder()
            .setDepartureTime("2 min (01:03)")
            .setDepartureName("179 Sollentuna station")
            .setStopName("Kista centrum")
            .setRealtime(true)
            .setProximityAssessment(ProximityAssessment.IMPOSSIBLE)
            .setTrafficType(TrafficType.BUS)
            .setDepartureColor(VariableValues.getCurrentScoreFor(Variable.BUS_COLOR_BLUE))
            .setSecondsLeft(157)
            .build(),
        responseItems.get(0).getDisplayItem());
    assertEquals(DataSelector.newBuilder()
        .setSid(9302)
        .setResourceHash("179 Sollentuna station".hashCode())
        .build(), responseItems.get(0).getSelector()); 
  }

  @Test
  public void testExplicitMetroSelection() {
    loader.addResponseFile("./testdata/realtimedepartures9302.json");

    SmartRequest.Builder request = buildStandardSmartRequest();
       request.setDeviceData(SelectionDeviceData.getDefaultInstance())
       //.setDebug(true) TODO
       .addExplicitSelector(DataSelector.newBuilder()
           .setSid(9302)
           .setResourceHash("11 Kungsträdgården".hashCode()));

    SmartResponse response = getResponse(request.build());
    assertNotNull(response);
    System.err.println(response.toString());

    List<SmartListData> responseItems = response.getListDataList();
    assertTrue(responseItems.size() > 0);
    assertEquals(
        ListItem.newBuilder()
            .setDepartureTime("28 min (01:29)")
            .setDepartureName("11 Kungsträdgården")
            .setStopName("Kista")
            .setRealtime(false)
            .setTrafficType(TrafficType.METRO)
            .setDepartureColor(VariableValues.getCurrentScoreFor(Variable.METRO_COLOR_BLUE))
            .setSecondsLeft(1680)
            .setDepartureMessage("11  Kungsträdg.   02:00           11  Kungsträdg.   02:30")
            .build(),
        responseItems.get(0).getDisplayItem());
    assertEquals(DataSelector.newBuilder()
        .setSid(9302)
        .setResourceHash("11 Kungsträdgården".hashCode())
        .build(), responseItems.get(0).getSelector()); 
  }
  
  @Test
  public void testSelectStopsOnly() {
    loader.addResponseFile("./testdata/realtimedepartures9302.json");
    SmartRequest.Builder request = buildStandardSmartRequest();
    request
        .setSearchQuery(SearchQuery.newBuilder().setQuery("T-Cent"))
        .setDeviceData(SelectionDeviceData.getDefaultInstance())
        .setStopInformationOnly(true)
        .build();

    SmartResponse response = getResponse(request.build());
    assertNotNull(response);
    System.err.println(response.toString());
    
    assertEquals(
        StopInformation.newBuilder()
            .setLat(59.331331)
            .setLng(18.060497)
            .setLongtName("T-Centralen (Stockholm)")
            .setShortName("T-Centralen")
            .setSid(9001)
            .build(),
        response.getStopInformation(0));
  }
}
