package se.locutus.util;

import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.concurrent.TimeUnit;

import se.locutus.departuredata.DepartureData;
import se.locutus.departuredata.MetroDepartureData;
import se.poochoo.Adapters;
import se.poochoo.proto.Messages.DataSelector;

import com.google.common.base.Function;
import com.google.common.base.Predicate;
import com.google.common.collect.ImmutableSet;
import com.google.inject.Inject;

public class Functions {

  /**
   * Predicate for checking if MetroDepartureData matches a set of departure strings
   * such as "95 Frihamnen".
   */
  public static final class MatchesDepartureString implements Predicate<MetroDepartureData>{
    private final ImmutableSet<String> departureString;
    public MatchesDepartureString(ImmutableSet<String> departureStrings) {
      this.departureString = departureStrings;
    }

    @Override
    public boolean apply(MetroDepartureData data) {
      return departureString.contains(
          String.format("%s %s", data.getLineNumber(), data.getDestination()));
    }
  }

  /**
   * Function that just grabs the hash from a DataSelector.
   */
  public static Function<DataSelector, Integer> DATASELECTOR_HASH =
      new Function<DataSelector, Integer>() {
        @Override
        public Integer apply(DataSelector selector) {
          return selector.getResourceHash();
        }
  };

  /*
   * Function that returns the hashcode of the string.
   * Input string should be of format "123 Departure".
   */
  public static Function<String, Integer> DEPARTURE_STRING_HASH =
      new Function<String, Integer>() {
        @Override
        public Integer apply(String departureString) {
          return departureString.hashCode();
        }
  };

  /*
   * Function that returns the departure unique name in the format
   * "nn destination".
   */
  public static Function<MetroDepartureData, String> DEPARTURE_NAME =
      new Function<MetroDepartureData, String>() {
        @Override
        public String apply(MetroDepartureData departureData) {
          StringBuilder sb = new StringBuilder(departureData.getLineNumber());
          sb.append(" ");
          sb.append(departureData.getDestination());
          return  sb.toString();
        }
  };

  /*
   * Function that returns the hashcode for the departureData.
   */
  public static Function<MetroDepartureData, Integer> DEPARTURE_DATA_HASH =
      new Function<MetroDepartureData, Integer>() {
        @Override
        public Integer apply(MetroDepartureData departureData) {
          return DEPARTURE_NAME.apply(departureData).hashCode();
        }
  };

  /*
   * Function that returns the amount of seconds until departure.
   */
  public static class SecondsUntilDepartureFunction
      implements Function<MetroDepartureData, Long> {
    private final java.time.Clock clock;
    @Inject
    public SecondsUntilDepartureFunction(java.time.Clock clock) {
      this.clock = clock;
    }
    private Long secondsUntilDeparture(DepartureData data) {
      return ChronoUnit.SECONDS.between(
          data.getExpectedDateTime(), clock.instant());
    }
    private Long secondsUntilDeparture(MetroDepartureData data) {
      String displayTime = data.getDisplayTime();
      int minutes = 0;
      if (displayTime.endsWith(" min")) {
        minutes = Integer.parseInt(displayTime.split(" ")[0]);
      }
      if (displayTime.contains(":")) {
        minutes = Adapters.minutesLeftFromTime(
            displayTime, clock.millis());
      }
      return TimeUnit.MINUTES.toSeconds(minutes);
    }

    @Override
    public Long apply(MetroDepartureData data) {
      if (data instanceof DepartureData) {
        return secondsUntilDeparture((DepartureData) data);
      }
      return secondsUntilDeparture(data);
    }
  };

  /*
   * Function that returns the number of seconds since data was loaded.
   */
  public static class SecondsSinceLoaded
      implements Function<MetroDepartureData, Long> {
    private final java.time.Clock clock;
    @Inject
    public SecondsSinceLoaded(java.time.Clock clock) {
      this.clock = clock;
    }

    @Override
    public Long apply(MetroDepartureData data) {
      return TimeUnit.MILLISECONDS.toSeconds(
          clock.instant().toEpochMilli() - data.getCreateTime().toEpochMilli());
    }
  };

  /*
   * Function that returns a human readable HH:mm string from seconds in the future.
   * If time is now 11:00 and the input seconds is 120, it will return 11:02
   */
  public static class HoursMinuteFormat implements Function<Long, String> {
    private static DateFormat HHMM = new SimpleDateFormat("HH:mm");

    private final java.time.Clock clock;
    @Inject
    public HoursMinuteFormat(java.time.Clock clock) {
      this.clock = clock;
    }

    @Override
    public String apply(Long secondsLeft) {
      return HHMM.format(
          new Date(clock.instant().plusSeconds(
              secondsLeft).toEpochMilli()));
    }
  };
}
