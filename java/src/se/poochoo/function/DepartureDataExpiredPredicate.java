package se.poochoo.function;

import se.locutus.departuredata.MetroDepartureData;

import com.google.common.base.Predicate;
import com.google.inject.Inject;

/**
 * Predicate returning true if data is expired.
 */
public class DepartureDataExpiredPredicate
    implements Predicate<MetroDepartureData> {
  private final Functions.SecondsUntilDepartureFunction untilDepartureFunction;
  private final Functions.SecondsSinceLoaded sinceLoadedFunction;
  @Inject
  public DepartureDataExpiredPredicate(
      Functions.SecondsUntilDepartureFunction untilDepartureFunction,
      Functions.SecondsSinceLoaded sinceLoadedFunction) {
    this.untilDepartureFunction = untilDepartureFunction;
    this.sinceLoadedFunction = sinceLoadedFunction;
  }

  /**
   * Return true if data is stale.
   */
  @Override
  public boolean apply(MetroDepartureData departureData) {
    long secondsLeftToDeparture = untilDepartureFunction.apply(departureData);
    long secondsSinceLoaded = sinceLoadedFunction.apply(departureData);
    // Return that data is stale if half of the time
    // until departure has passed.
    if (secondsLeftToDeparture / 2 < secondsSinceLoaded) {
      return true;
    }
    return false;
  }
}
