package se.poochoo.testing;

import static org.junit.Assert.assertEquals;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.TimeUnit;

import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import se.locutus.PositionMappingProvider;
import se.locutus.db.PositionCache;
import se.locutus.db.PositionMapping;
import se.locutus.db.PositionQuery;
import se.locutus.db.SQLWrapper;
import se.locutus.testing.MockHttpServletRequest;
import se.locutus.testing.util.PooChooTestModule;
import se.locutus.testing.util.TestDataLoader;
import se.locutus.testing.util.TestUtil;
import se.locutus.util.Debug;
import se.poochoo.RankedStop;
import se.poochoo.RequestDistanceCache;
import se.poochoo.comparators.PositionMappingComparator;
import se.poochoo.proto.Messages.ScoreItem;
import se.poochoo.proto.Messages.ScoreItem.ScoreType;
import se.poochoo.proto.Messages.SearchQuery;
import se.poochoo.proto.Messages.SelectionDeviceData;
import se.poochoo.proto.Messages.SelectionDeviceData.Position;
import se.poochoo.proto.Messages.SmartRequest;
import se.poochoo.proto.Messages.SmartResponse;
import se.poochoo.proto.Messages.StopScore;

import com.google.common.base.Stopwatch;
import com.google.common.collect.FluentIterable;
import com.google.common.collect.ImmutableList;
import com.google.common.collect.Lists;
import com.google.guiceberry.junit4.GuiceBerryRule;
import com.google.inject.Inject;
import com.google.inject.Provider;

public class PositionMappingComparatorTest {
  private static final Position CITY_CENTER = Position.newBuilder()
      .setLat(59.327585)
      .setLng(18.064957)
      .build();

  @Rule
  public final GuiceBerryRule guiceBerry =
      new GuiceBerryRule(PooChooTestModule.class);

  @Inject
  private MockHttpServletRequest request;
  @Inject
  private Provider<RequestDistanceCache> distanceCacheProvider;
  @Inject
  private PositionMappingProvider positionMappingProvider;
  @Inject
  private PositionQuery positionQuery;
  @Inject
  private TestDataLoader loader;
  @Inject
  private PositionCache positionCache;
  
  @Before
  public void setup() throws Exception {
    positionCache.clear();
    TestUtil.clearDbAndPutTestMappings();
    TestUtil.addStopsNearCenter();
    loader.loadDefaultResultsAndClearCache();
    positionCache.clear();
  }
  
  @After
  public void after() {
    Debug.disable();
    System.err.println("Tearing down test " + getClass());
  }

  private SmartResponse sort(List<RankedStop> list) {
    SmartResponse.Builder builder = SmartResponse.newBuilder();
    Collections.sort(list, new PositionMappingComparator(
        distanceCacheProvider.get(),
        SearchQuery.getDefaultInstance(),
        builder,
        list));
    return builder.build();
  }

  private ImmutableList<RankedStop> sort(RankedStop ... stops) {
    return FluentIterable.from(
        ImmutableList.copyOf(stops))
        .toSortedList(
        new PositionMappingComparator(
            distanceCacheProvider.get(),
            SearchQuery.getDefaultInstance(),
            null,
            ImmutableList.copyOf(stops)));
  }

  private RankedStop stop(int sid) {
    return new RankedStop(positionMappingProvider.getForSid(sid));
  }

  private List<RankedStop> toRankedStops(
      List<PositionMapping> list) {
    ArrayList<RankedStop> stops = Lists.newArrayList();
    for (PositionMapping mapping : list) {
       stops.add(new RankedStop(mapping));
    }
    return stops;
  }

  private StopScore scoreFor(SmartResponse response, int sid) {
    for (StopScore score : response.getStopScoreList()) {
      if (score.getSid() == sid) {
        return score;
      }
    }
    throw new IllegalArgumentException();
  }

  @Test
  public void testBasicSorting() throws SQLException {
    request.setRequest(SmartRequest.getDefaultInstance());
   // assertEquals(
        // T-Centralen vs Kista. 
        // T-Centralen will be ranked higher.
     //   ImmutableList.of(stop(1002), stop(9302)),
       // sort(stop(9302), stop(1002)));
    SmartResponse response = sort(Lists.newArrayList(stop(9302), stop(1002)));
    assertEquals(2, response.getStopScoreCount());
    assertEquals(ImmutableList.of(
        ScoreItem.newBuilder()
            .setScoreType(ScoreType.TRAFFIC_TYPE)
            .setScore(350)
            .build(),
        ScoreItem.newBuilder()
            .setScoreType(ScoreType.DEPARTURE_COUNT)
            .setScore(32)
            .build()),
        scoreFor(response, 1002).getScoreByItemList());
    assertEquals(ImmutableList.of(
        ScoreItem.newBuilder()
            .setScoreType(ScoreType.TRAFFIC_TYPE)
            .setScore(200)
            .build(),
        ScoreItem.newBuilder()
            .setScoreType(ScoreType.DEPARTURE_COUNT)
            .setScore(10)
            .build()),
        scoreFor(response, 9302).getScoreByItemList());
  }

  @Test
  public void testPositionSorting() {
    request.setRequest(SmartRequest.newBuilder()
        .setDeviceData(SelectionDeviceData.newBuilder()
            .setPosition(CITY_CENTER))
        .build());
    List<PositionMapping> stops = positionQuery.findByCoordinates(CITY_CENTER);
    assertEquals(101, stops.size());
    Stopwatch watch = Stopwatch.createStarted();
    // Let's measure the time it takes to sort 60 stops 10000 times.
    // This used to take around 27 seconds on my machine,
    // But since we now cache the distances to all stops used in 
    // the request, it now takes closer to 3.2s. Yay!
    for (int i = 0; i < 10000; i++) {
      sort(toRankedStops(stops));
    }
    watch.stop();
    System.err.println(String.format("Sorted in %s ms", 
        watch.elapsed(TimeUnit.MILLISECONDS)));
  }
}
