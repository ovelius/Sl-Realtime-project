package se.poochoo.testing;

import static org.junit.Assert.assertEquals;

import java.util.List;

import org.junit.Before;
import org.junit.Ignore;
import org.junit.Test;

import se.locutus.db.PositionCache;
import se.locutus.db.PositionMapping;
import se.locutus.db.SQLWrapper;
import se.locutus.util.Debug;
import se.poochoo.PositionMappingRanking;
import se.poochoo.StopSelector;
import se.poochoo.proto.Messages.SearchQuery;
import se.poochoo.proto.Messages.SelectionUserData;
import se.poochoo.proto.Messages.SmartRequest;
import se.poochoo.proto.Messages.StopDataSelector;

public class StopSelectorTest {

  private StopSelector selector;
  private long TEST_SID = 1000;
  private PositionMapping testMapping;

  @Before
  public void setup() {
    SQLWrapper.testModeOn();
    Debug.enable();
    selector = new StopSelector();
    PositionCache.clear();
    testMapping = PositionMapping.injectMappingForTest(TEST_SID, "Centralen", 58.0, 18.0, 2);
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
  @Ignore
  public void testSelectBySearchQuery() {
    SmartRequest request = SmartRequest.newBuilder()
        .setSearchQuery(SearchQuery.newBuilder()
            .setQuery("Centra"))
        .build();

    List<PositionMappingRanking> result = selector.selectStopsFromQuery(request, null);
    System.err.println(result);
    assertEquals(1, result.size());
    assertEquals(testMapping, result.get(0).getPositionMapping());
  }
  
}
