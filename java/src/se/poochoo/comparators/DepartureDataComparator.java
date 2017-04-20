package se.poochoo.comparators;

import java.util.Comparator;

import se.locutus.departuredata.DepartureData;
import se.poochoo.function.Functions;
import se.poochoo.function.Functions.SecondsUntilDepartureFunction;

import com.google.inject.Inject;

/**
 * Sorts departures according to when they are about to depart, 
 * the departure departing closest in time will have highst priority.
 */
public class DepartureDataComparator implements Comparator<DepartureData> {

  private final Functions.SecondsUntilDepartureFunction secondsLeftFunction;

  @Inject
  public DepartureDataComparator(
      SecondsUntilDepartureFunction secondsLeftFunction) {
    this.secondsLeftFunction = secondsLeftFunction;
  }

  @Override
  public int compare(DepartureData data1, DepartureData data2) {
    return (int) (secondsLeftFunction.apply(data1) - secondsLeftFunction.apply(data2));
  }
}
