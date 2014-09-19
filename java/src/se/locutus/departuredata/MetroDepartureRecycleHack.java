package se.locutus.departuredata;

import java.util.Collection;

import se.locutus.util.Debug;
import se.poochoo.Statistics;
import se.poochoo.function.DepartureDataExpiredPredicate;
import se.poochoo.function.Functions.SecondsUntilDepartureFunction;

import com.google.common.collect.ImmutableList;
import com.google.inject.Inject;

/**
 * When loading in new data sometimes the MetroDepartureData:s 
 * are not there.
 * 
 * This is a utility class for transferring the old MetroDepartureData:s to the 
 * new StopDepartureData object, if not newer information is available.
 */
public class MetroDepartureRecycleHack {
  private static final long MAX_ALLOWED_DIFF = 180L;
  private static final long MIN_SECONDS_LEFT = 61L;
  @Inject
  private SecondsUntilDepartureFunction secondsUntilDepartureFunction;
  @Inject
  private DepartureDataExpiredPredicate expiredPredicate;

  public void recycleMetroDepartures(
      ImmutableList.Builder<MetroDepartureData> recycled,
      Collection<MetroDepartureData> newGeneration,
      Collection<MetroDepartureData> oldGeneration) {
    if (newGeneration.size() < oldGeneration.size()) {
      for (MetroDepartureData oldData : oldGeneration) {
        // Data has not expired, so consider keeping it.
        long secondsUntilDeparture = secondsUntilDepartureFunction.apply(oldData);
        if (secondsUntilDeparture > MIN_SECONDS_LEFT && !expiredPredicate.apply(oldData)) {
          boolean existsInNewData = hasMatchingNewDeparture(newGeneration, oldData);
          if (!existsInNewData) {
            recycled.add(oldData);
            Debug.printFormat(getClass(), "Recycling %s not present in newData" , oldData);
            Statistics.report(getClass(), "ReycledMetroDeparture");
          }
        }
      }
    }
  }

  /**
   * Check if there is new data matching the old data.
   * @return true if newGeneration contains data matching oldData.
   */
  private boolean hasMatchingNewDeparture(
      Collection<MetroDepartureData> newGeneration,
      MetroDepartureData oldData) {
    for (MetroDepartureData newData : newGeneration) {
      if (oldData.getDestination().equals(newData.getDestination())
          && oldData.getLineNumber().equals(newData.getLineNumber())) {
        long secondsLeftNew = secondsUntilDepartureFunction.apply(newData);
        long secondsLeftOld = secondsUntilDepartureFunction.apply(oldData);
        // Consider departures to be equal if the diff is less than three minutes.
        if (Math.abs(secondsLeftOld - secondsLeftNew) < MAX_ALLOWED_DIFF) {
          // This item is matching.
          return true;
        }
      }
    }
    return false;
  }
}
