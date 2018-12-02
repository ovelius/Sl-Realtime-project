package se.poochoo.testing;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.util.List;

import org.junit.After;
import org.junit.Before;
import org.junit.Ignore;
import org.junit.Rule;
import org.junit.Test;

import se.locutus.GenericDataLoadingCache;
import se.locutus.db.PositionMapping;
import se.locutus.db.SQLWrapper;
import se.locutus.departuredata.StopDepartureData;
import se.locutus.testing.MockHttpServletRequest;
import se.locutus.testing.util.PooChooTestModule;
import se.locutus.testing.util.TestDataLoader;
import se.locutus.testing.util.TestUtil;
import se.locutus.util.Debug;
import se.poochoo.RankedStop;
import se.poochoo.StopSelector;
import se.poochoo.VariableValues;
import se.poochoo.VariableValues.Variable;
import se.poochoo.proto.Messages.DataSelector;
import se.poochoo.proto.Messages.SearchQuery;
import se.poochoo.proto.Messages.SelectionDeviceData;
import se.poochoo.proto.Messages.SelectionUserData;
import se.poochoo.proto.Messages.SmartRequest;
import se.poochoo.proto.Messages.StopDataSelector;

import com.google.common.base.Predicates;
import com.google.guiceberry.junit4.GuiceBerryRule;
import com.google.inject.Inject;

public class StopSelectorTest {
  @Rule
  public final GuiceBerryRule guiceBerry =
      new GuiceBerryRule(PooChooTestModule.class);

  @Inject
  private StopSelector selector;
  @Inject
  private MockHttpServletRequest httpRequest;
  @Inject
  private TestDataLoader loader;
  @Inject
  private GenericDataLoadingCache<Integer, StopDepartureData> dataCache;
  

  private final long TEST_SID = 2222;
  private PositionMapping testMapping;
  private final double LAT = 59.327585;
  private final double LNG = 18.064957;

  private final double LAT_2 = 59.275903;
  private final double LNG_2 = 17.889947;

  @Before
  public void setup() throws Exception {
    TestUtil.clearDbAndPutTestMappings();
    testMapping = new PositionMapping(TEST_SID);
    if (!testMapping.isInitialized()) {
      testMapping = PositionMapping.createForTest(
          TEST_SID, "Ng-Centralen", 59.331134, 18.057657, 2);
      testMapping.save();
    }
    loader.addResponseFileAndClearCache("./testdata/realtimedepartures1002-ng.json");
    dataCache.get(1002, Predicates.<StopDepartureData>alwaysTrue());
    loader.addResponseFileAndClearCache("./testdata/realtimedepartures9302-ng.json");
    dataCache.get(9302, Predicates.<StopDepartureData>alwaysTrue());
    loader.addResponseFileAndClearCache("./testdata/realtimedepartures9162-ng.json");
    dataCache.get(9162, Predicates.<StopDepartureData>alwaysTrue());
  }

  @After
  public void tearDown() {
    SQLWrapper.setDisabled(false);
  }

  private boolean containsDepartureLike(PositionMapping mapping, String like) {
    for (String departure : mapping.getDeparturesLegacy()) {
      if (departure.contains(like)) {
        return true;
      }
    }
    return false;
  }

  private List<RankedStop> selectStops(SmartRequest request) {
    httpRequest.setRequest(request);
    return selector.selectStopsFromQuery(request, null);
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

    List<RankedStop> result = selectStops(request);
    assertEquals(1, result.size());
    assertEquals(testMapping, result.get(0).getPositionMapping());
  }

  @Test 
  public void testSelectByExplicit() {
    SmartRequest request = SmartRequest.newBuilder()
        .setUserSelection(SelectionUserData.newBuilder()
            .addPromotions(StopDataSelector.newBuilder()
                .setSid(TEST_SID + 1)))
        .addExplicitSelector(DataSelector.newBuilder()
            .setSid(TEST_SID))
        .build();
    httpRequest.setRequest(request);

    List<RankedStop> result = selectStops(request);
    assertEquals(1, result.size());
    assertEquals(testMapping, result.get(0).getPositionMapping());
  }

  @Test
  public void testSelectBySearchQuery() {
    PositionMapping expectedMapping = new PositionMapping(TEST_SID);
    SmartRequest request = SmartRequest.newBuilder()
        .setSearchQuery(SearchQuery.newBuilder()
            .setQuery(expectedMapping.getName()))
        .build();

    List<RankedStop> result = selectStops(request);
    assertEquals(1, result.size());
    assertEquals(expectedMapping, result.get(0).getPositionMapping());
  }

  @Test
  public void testSelectBySearchQueryMatchDeparture() {
    SmartRequest request = SmartRequest.newBuilder()
        .setSearchQuery(SearchQuery.newBuilder()
            .setQuery("11"))
        .build();

    List<RankedStop> result = selectStops(request);
    assertEquals(2, result.size());

    for (RankedStop mapping : result) {
      assertTrue(containsDepartureLike(mapping.getPositionMapping(), "11 "));
    }
  }

  @Test
  public void testSelectByPositionDense() throws Exception {
    TestUtil.addStopsNearCenter();
    int maxExpectedDistance = 1500;
    SmartRequest request = SmartRequest.newBuilder()
        .setDeviceData(SelectionDeviceData.newBuilder()
            .setPosition(SelectionDeviceData.Position.newBuilder()
                .setLat(LAT)
                .setLng(LNG)))
        .build();

    List<RankedStop> result = selectStops(request);
    assertEquals(VariableValues.getCurrentScoreFor(Variable.MAX_STOPS_TO_SELECT), result.size());
    for (RankedStop mapping : result) {
      mapping.getPositionMapping().refresh();
      float dst = mapping.getPositionMapping().getRealDistance(LAT, LNG);
      if (dst > maxExpectedDistance) {
        fail(mapping + " is more than " +maxExpectedDistance + " meters away from position, was " + dst);
      }
    }
  }

  @Test
  @Ignore // No sparse stops.
  public void testSelectByPositionSparse() {
    int maxExpectedDistance = 1500;
    SmartRequest request = SmartRequest.newBuilder()
        .setDeviceData(SelectionDeviceData.newBuilder()
            .setPosition(SelectionDeviceData.Position.newBuilder()
                .setLat(LAT_2)
                .setLng(LNG_2)))
        .build();

    List<RankedStop> result = selectStops(request);
    assertEquals(12, result.size());
    for (RankedStop mapping : result) {
      mapping.getPositionMapping().refresh();
      float dst = mapping.getPositionMapping().getRealDistance(LAT_2, LNG_2);
      if (dst > maxExpectedDistance) {
        fail(mapping + " is more than " +maxExpectedDistance + " meters away from position, was " + dst);
      }
    }
  }
}
