package se.poochoo.testing;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.sql.Connection;
import java.util.List;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.mockito.Mockito;

import se.locutus.db.PositionMapping;
import se.locutus.db.PositionQuery;
import se.locutus.db.SQLWrapper;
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

import com.google.inject.AbstractModule;
import com.google.inject.Guice;

public class StopSelectorTest {

  private StopSelector selector;
  private final long TEST_SID = 1000;
  private PositionMapping testMapping;
  private final double LAT = 59.327585;
  private final double LNG = 18.064957;

  @Before
  public void setup() {
    SQLWrapper.setDisabled(true);
    Debug.enable();
    testMapping = PositionMapping.createForTest(TEST_SID, "Centralen", 58.0, 18.0, 2);
    selector = Guice.createInjector(new AbstractModule() {
      @Override
      protected void configure() {
        bind(Connection.class).toInstance(Mockito.mock(Connection.class));
        bind(PositionQuery.class).toInstance(
            TestUtil.forTest(
                testMapping,
                PositionMapping.createForTest(TEST_SID + 1, "Centralen", 58.0, 18.0, 2)
            ));
      }})
      .getInstance(StopSelector.class);
  }

  @After
  public void tearDown() {
    SQLWrapper.setDisabled(false);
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

    List<RankedStop> result = selector.selectStopsFromQuery(request, null);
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

    List<RankedStop> result = selector.selectStopsFromQuery(request, null);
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

    List<RankedStop> result = selector.selectStopsFromQuery(request, null);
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

    List<RankedStop> result = selector.selectStopsFromQuery(request, null);
    System.err.println(result);
    assertEquals(5, result.size());

    for (RankedStop mapping : result) {
      assertTrue(containsDepartureLike(mapping.getPositionMapping(), "865"));
    }
  }

  @Test
  public void testSelectByPosition() {
    int maxExpectedDistance = 1500;
    SmartRequest request = SmartRequest.newBuilder()
        .setDeviceData(SelectionDeviceData.newBuilder()
            .setPosition(SelectionDeviceData.Position.newBuilder()
                .setLat(LAT)
                .setLng(LNG)))
        .build();

    List<RankedStop> result = selector.selectStopsFromQuery(request, null);
    System.err.println(result);
    assertEquals(VariableValues.getCurrentScoreFor(Variable.MAX_STOPS_TO_SELECT), result.size());
    for (RankedStop mapping : result) {
      mapping.getPositionMapping().refresh();
      float dst = mapping.getPositionMapping().getRealDistance(LAT, LNG);
      if (dst > maxExpectedDistance) {
        fail(mapping + " is more than " +maxExpectedDistance + " meters away from position, was " + dst);
      }
    }
  }
}
