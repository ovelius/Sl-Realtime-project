package se.poochoo.function;

import java.time.Duration;
import java.time.Instant;
import java.util.Collection;
import java.util.List;

import se.locutus.departuredata.DepartureData;
import se.locutus.departuredata.StopDepartureData;
import se.locutus.proto.Ng;
import se.locutus.proto.Ng.LineFilter;
import se.poochoo.VariableValues;
import se.poochoo.VariableValues.Variable;
import se.poochoo.proto.Messages.DataSelector;

import com.google.common.base.Predicate;
import com.google.common.base.Predicates;
import com.google.common.collect.FluentIterable;
import com.google.common.collect.ImmutableSet;

public class ExpiredPredicateWithSelectors implements Predicate<StopDepartureData> {

  public static final Duration ALWAYS_FRESH_SECONDS = Duration.ofSeconds(30);
  private static Duration REQUIRE_REFRESH_TIME = Duration.ofMinutes(30);
  private final Predicate<DepartureData> matchDepaturesPredicate;
  private final Predicate<DepartureData> expiredPredicate;

  private ExpiredPredicateWithSelectors(
      Predicate<DepartureData> matchDepaturesPredicate,
      Predicate<DepartureData> expiredPredicate) {
    this.matchDepaturesPredicate = matchDepaturesPredicate;
    this.expiredPredicate = expiredPredicate;
  }

  public static ExpiredPredicateWithSelectors any(
      Predicate<DepartureData> expiredPredicate) {
    return new ExpiredPredicateWithSelectors(
        // Match all departures.
        Predicates.<DepartureData>alwaysTrue(),
        expiredPredicate);
  }
  
  private static class IntegerSetPredicate implements Predicate<DepartureData> {
    private final ImmutableSet<Integer> matchesHash;
    public IntegerSetPredicate(List<DataSelector> selectors) {
      matchesHash = FluentIterable
          .from(selectors)
          .transform(Functions.DATASELECTOR_HASH)
          .toSet();
    }
    public IntegerSetPredicate(Collection<String> selectors) {
      matchesHash = FluentIterable
          .from(selectors)
          .transform(Functions.DEPARTURE_STRING_HASH)
          .toSet();
    }
    @Override
    public boolean apply(DepartureData depatureData) {
      return matchesHash.contains(Functions.DEPARTURE_DATA_HASH.apply(depatureData));
    }
  }

  public static ExpiredPredicateWithSelectors forDataSelectors(
      List<DataSelector> selectors,
      Predicate<DepartureData> expiredPredicate) {
    return new ExpiredPredicateWithSelectors(
        new IntegerSetPredicate(selectors), expiredPredicate);
  }

  public static ExpiredPredicateWithSelectors forDepartureLists(
      ImmutableSet<String> departureStrings,
      Predicate<DepartureData> expiredPredicate) {
    return new ExpiredPredicateWithSelectors(
        new IntegerSetPredicate(departureStrings), expiredPredicate);
  }
  
  public static ExpiredPredicateWithSelectors forLineFilter(
      LineFilter lineFiler,
      Predicate<DepartureData> expiredPredicate) {
    return new ExpiredPredicateWithSelectors(
        new Functions.MatchesLineFilter(lineFiler), expiredPredicate);
  }

  /**
   * Return true if the input DepartureData is considered invalid or expired.
   */
  @Override
  public boolean apply(StopDepartureData data) {
    Instant now = Instant.now();
    if (data.getCreateTime().plus(ALWAYS_FRESH_SECONDS)
        .isAfter(now)) {
      // So new we consider it fresh.
      return false;
    }
    if (data.getCreateTime().plus(REQUIRE_REFRESH_TIME)
        .isBefore(now)) {
      // Very very old, require refresh.
      return true;
    }
    if (data.getDepartureData().isEmpty() &&
        data.getCreateTime().plus(Duration.ofSeconds(
            VariableValues.getCurrentScoreFor(Variable.CACHE_TIME_NO_DEPARTURES)))
            .isBefore(now)) {
      return true;
    }
    return checkFreshness(data);
  }
  
  /**
   * Make sure no data we are interested in have expire, as according to our 
   * expired predicate.
   * @return true if stale item was found, false otherwise.
   */
  private boolean checkFreshness(StopDepartureData data) {
    for (DepartureData dataItem : data.getDepartureData()) {
      // Check if we're interested in this depature.
      if (!matchDepaturesPredicate.apply(dataItem)) {
        continue;
      }
      if (expiredPredicate.apply(dataItem)) {
        return true;
      }
    }
    return false;
  }
}
