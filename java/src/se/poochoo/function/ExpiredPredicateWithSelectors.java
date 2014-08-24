package se.poochoo.function;

import java.time.Instant;
import java.util.List;

import se.locutus.departuredata.MetroDepartureData;
import se.locutus.departuredata.StopDepartureData;
import se.poochoo.proto.Messages.DataSelector;

import com.google.common.base.Predicate;
import com.google.common.collect.FluentIterable;
import com.google.common.collect.ImmutableSet;

public class ExpiredPredicateWithSelectors implements Predicate<StopDepartureData> {

  public static final int ALWAYS_FRESH_SECONDS = 30;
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
    if (data.getCreateTime().plusSeconds(ALWAYS_FRESH_SECONDS)
        .isAfter(Instant.now())) {
      // So new we consider it fresh.
      return false;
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
