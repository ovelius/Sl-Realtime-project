package se.poochoo.testing;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.List;

import org.junit.Before;
import org.junit.Test;

import se.locutus.db.PositionCache;
import se.locutus.db.PositionMapping;
import se.locutus.db.SQLWrapper;
import se.locutus.util.Debug;
import se.poochoo.PositionMappingRanking;
import se.poochoo.StopSelector;
import se.poochoo.proto.Messages.SearchQuery;
import se.poochoo.proto.Messages.SelectionDeviceData;
import se.poochoo.proto.Messages.SelectionUserData;
import se.poochoo.proto.Messages.SmartRequest;
import se.poochoo.proto.Messages.StopDataSelector;

public class StopSelectorTest {

  private StopSelector selector;
  private long TEST_SID = 1000;
  private PositionMapping testMapping;
  private final double LAT = 59.327585;
  private final double LNG = 18.064957;

  @Before
  public void setup() {
    SQLWrapper.testModeOn();
    Debug.enable();
    selector = new StopSelector();
    PositionCache.clear();
    testMapping = PositionMapping.injectMappingForTest(TEST_SID, "Centralen", 58.0, 18.0, 2);
  }

  private boolean containsDepartureLike(PositionMapping mapping, String like) {
    for (String departure : mapping.getDepartures()) {
      if (departure.contains(like)) {
        return true;
      }
    }
    return false;
  }

  @Test 
  public void testSelectByPromotions() {
    SmartRequest request = SmartRequest.newBuilder()
        .setUserSelection(SelectionUserData.newBuilder()
            .addPromotions(StopDataSelector.newBuilder()
                .setSid(TEST_SID))
            // Duplicate - will be removed.
            .addPromotions(StopDataSelector.newBuilder()
                .setSid(TEST_SID)))
        .build();

    List<PositionMappingRanking> result = selector.selectStopsFromQuery(request, null);
    assertEquals(1, result.size());
    assertEquals(testMapping, result.get(0).getPositionMapping());
  }

  @Test
  public void testSelectBySearchQuery() {
    PositionMapping expectedMapping = new PositionMapping(9303);
    SmartRequest request = SmartRequest.newBuilder()
        .setSearchQuery(SearchQuery.newBuilder()
            .setQuery(expectedMapping.getName()))
        .build();

    List<PositionMappingRanking> result = selector.selectStopsFromQuery(request, null);
    System.err.println(result);
    assertEquals(1, result.size());
    assertEquals(expectedMapping, result.get(0).getPositionMapping());
  }

  @Test
  public void testSelectBySearchQueryMatchDeparture() {
    SmartRequest request = SmartRequest.newBuilder()
        .setSearchQuery(SearchQuery.newBuilder()
            .setQuery("865"))
        .build();

    List<PositionMappingRanking> result = selector.selectStopsFromQuery(request, null);
    System.err.println(result);
    assertEquals(2, result.size());

    assertTrue(containsDepartureLike(result.get(0).getPositionMapping(), "865"));
    assertTrue(containsDepartureLike(result.get(1).getPositionMapping(), "865"));
  }

  @Test
  public void testSelectByPosition() {
    SmartRequest request = SmartRequest.newBuilder()
        .setDeviceData(SelectionDeviceData.newBuilder()
            .setPosition(SelectionDeviceData.Position.newBuilder()
                .setLat(LAT)
                .setLng(LNG)))
        .build();

    List<PositionMappingRanking> result = selector.selectStopsFromQuery(request, null);
    System.err.println(result);
    assertEquals(3, result.size());
    for (PositionMappingRanking mapping : result) {
      float dst = mapping.getPositionMapping().getRealDistance(LAT, LNG);
      assertTrue(dst < 1000);
    }
  }
}
