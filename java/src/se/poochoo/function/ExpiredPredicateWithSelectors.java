package se.poochoo.function;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

import se.locutus.departuredata.MetroDepartureData;
import se.locutus.departuredata.StopDepartureData;
import se.poochoo.proto.Messages.DataSelector;

import com.google.common.base.Predicate;
import com.google.common.collect.FluentIterable;
import com.google.common.collect.ImmutableSet;

public class ExpiredPredicateWithSelectors implements Predicate<StopDepartureData> {

  public static final Duration ALWAYS_FRESH_SECONDS = Duration.ofSeconds(30);
  private static Duration REQUIRE_REFRESH_TIME = Duration.ofMinutes(30);
  private final ImmutableSet<Integer> requiredFresh;
  private final Predicate<MetroDepartureData> expiredPredicate;

  private ExpiredPredicateWithSelectors(
      ImmutableSet<Integer> requiredFresh,
      Predicate<MetroDepartureData> expiredPredicate) {
    this.requiredFresh = requiredFresh;
    this.expiredPredicate = expiredPredicate;
  }

  public static ExpiredPredicateWithSelectors any(
      Predicate<MetroDepartureData> expiredPredicate) {
    return new ExpiredPredicateWithSelectors(
        ImmutableSet.<Integer>of(),
        expiredPredicate);
  }

  public static ExpiredPredicateWithSelectors forDataSelectors(
      List<DataSelector> selectors,
      Predicate<MetroDepartureData> expiredPredicate) {
    return new ExpiredPredicateWithSelectors(FluentIterable
        .from(selectors)
        .transform(Functions.DATASELECTOR_HASH)
        .toSet(), expiredPredicate);
  }

  public static ExpiredPredicateWithSelectors forDepartureLists(
      ImmutableSet<String> departureStrings,
      Predicate<MetroDepartureData> expiredPredicate) {
    return new ExpiredPredicateWithSelectors(FluentIterable
        .from(departureStrings)
        .transform(Functions.DEPARTURE_STRING_HASH)
        .toSet(), expiredPredicate);
  }

  /**
   * Make sure all departures in data with hashes hashesRequiredFresh
   * are fresh as according to the expiredPredicate.
   * @return true if stale item was found, false otherwise.
   */
  private boolean checkFreshness(
      Iterable<Integer> hashesRequiredFresh, StopDepartureData data) {
    for (Integer checkFresh : hashesRequiredFresh) {
      for (MetroDepartureData dataItem :
            data.getDeparturesByHash().get(checkFresh)) {
        // Considered invalid.
        if (expiredPredicate.apply(dataItem)) {
          return true;
        }
      }
    }
    return false;
  }

  private boolean checkExplicitItemsForFreshness(StopDepartureData data) {
     // Check the things we require to be fresh.
    return checkFreshness(requiredFresh, data);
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
    if (!requiredFresh.isEmpty()) {
      // Only the explicit ones are required to be fresh.
      return checkExplicitItemsForFreshness(data);
    } else {
      // All the departures cached are required to be fresh.
      return checkFreshness(data.getDeparturesByHash().keySet(), data); 
    }
  }
}
