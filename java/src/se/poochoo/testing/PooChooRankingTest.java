package se.poochoo.testing;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.io.File;
import java.util.List;

import org.junit.Before;
import org.junit.Test;

import se.locutus.connection.DocumentManager;
import se.locutus.db.PositionCache;
import se.locutus.db.PositionMapping;
import se.locutus.db.SQLWrapper;
import se.locutus.util.Debug;
import se.locutus.util.DepartureStatistics;
import se.poochoo.DepartureFetcher;
import se.poochoo.DepartureSelector;
import se.poochoo.SmartRequestHandler;
import se.poochoo.StopSelector;
import se.poochoo.proto.Messages.ListItem;
import se.poochoo.proto.Messages.SelectionDeviceData;
import se.poochoo.proto.Messages.SelectionUserData;
import se.poochoo.proto.Messages.SmartListData;
import se.poochoo.proto.Messages.SmartRequest;
import se.poochoo.proto.Messages.SmartRequestHeader;
import se.poochoo.proto.Messages.SmartResponse;
import se.poochoo.proto.Messages.StopDataSelector;
import se.poochoo.proto.Messages.ListItem.TrafficType;

public class PooChooRankingTest {

  private SmartRequestHandler handler;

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
  public void setup() {
    handler = new SmartRequestHandler(
        new StopSelector(), new DepartureFetcher(), new DepartureSelector());
    SQLWrapper.testModeOn();
    DepartureStatistics.setEnabled(false);
    PositionCache.enable();
    PositionCache.clear();
    PositionMapping.injectMappingForTest(1000, "Medborgarplatsen", 19.2, 0, 1);

  }

  @Test 
  public void testPromotion() {
	Debug.enable();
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
            .setDepartureTime("0 min")
            .setDepartureName("66 Sofia")
            .setStopName("Medborgarplatsen")
            .setTrafficType(TrafficType.BUS)
            .setMinutesLeft(0)
            .build(),
        responseItems.get(0).getDisplayItem());
    assertEquals(
        ListItem.newBuilder()
            .setDepartureTime("13 min")
            .setDepartureName("59 Norra Hammarbyhamnen")
            .setStopName("Medborgarplatsen")
            .setTrafficType(TrafficType.BUS)
            .setMinutesLeft(0) // Test does not allow this :(
            .build(),
        responseItems.get(1).getDisplayItem());
  }
}
