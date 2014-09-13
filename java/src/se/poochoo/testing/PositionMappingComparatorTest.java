package se.poochoo.testing;

import static org.junit.Assert.assertEquals;

import java.util.Collections;
import java.util.List;

import org.junit.Rule;
import org.junit.Test;

import se.locutus.PositionMappingProvider;
import se.locutus.testing.MockHttpServletRequest;
import se.locutus.testing.util.PooChooTestModule;
import se.poochoo.RankedStop;
import se.poochoo.RequestDistanceCache;
import se.poochoo.comparators.PositionMappingComparator;
import se.poochoo.proto.Messages.ScoreItem;
import se.poochoo.proto.Messages.ScoreItem.ScoreType;
import se.poochoo.proto.Messages.SearchQuery;
import se.poochoo.proto.Messages.SmartRequest;
import se.poochoo.proto.Messages.SmartResponse;
import se.poochoo.proto.Messages.StopScore;

import com.google.common.collect.FluentIterable;
import com.google.common.collect.ImmutableList;
import com.google.common.collect.Lists;
import com.google.guiceberry.junit4.GuiceBerryRule;
import com.google.inject.Inject;
import com.google.inject.Provider;

public class PositionMappingComparatorTest {
  @Rule
  public final GuiceBerryRule guiceBerry =
      new GuiceBerryRule(PooChooTestModule.class);

  @Inject
  private MockHttpServletRequest request;
  @Inject
  private Provider<RequestDistanceCache> distanceCacheProvider;
  @Inject
  private PositionMappingProvider positionMappingProvider;

  private SmartResponse sort(List<RankedStop> list) {
    SmartResponse.Builder builder = SmartResponse.newBuilder();
    Collections.sort(list, new PositionMappingComparator(
        distanceCacheProvider.get(), SearchQuery.getDefaultInstance(), builder));
    return builder.build();
  }

  private ImmutableList<RankedStop> sort(RankedStop ... stops) {
    return FluentIterable.from(
        ImmutableList.copyOf(stops))
        .toSortedList(
        new PositionMappingComparator(
            distanceCacheProvider.get(),
            SearchQuery.getDefaultInstance(), null));
  }

  private RankedStop stop(int sid) {
    return new RankedStop(positionMappingProvider.getForSid(sid));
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
  public void testBasicSorting() {
    request.setRequest(SmartRequest.getDefaultInstance());
    assertEquals(
        // T-Centralen vs Kista. 
        // T-Centralen will be ranked higher.
        ImmutableList.of(stop(1002), stop(9302)),
        sort(stop(9302), stop(1002)));
    SmartResponse response = sort(Lists.newArrayList(stop(9302), stop(1002)));
    assertEquals(2, response.getStopScoreCount());
    assertEquals(ImmutableList.of(
        ScoreItem.newBuilder()
            .setScoreType(ScoreType.TRAFFIC_TYPE)
            .setScore(350)
            .build(),
        ScoreItem.newBuilder()
            .setScoreType(ScoreType.DEPARTURE_COUNT)
            .setScore(100)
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
}
