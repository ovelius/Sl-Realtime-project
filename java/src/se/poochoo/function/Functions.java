package se.poochoo.function;

import java.text.DateFormat;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Calendar;
import java.util.Comparator;
import java.util.Date;
import java.util.GregorianCalendar;
import java.util.List;
import java.util.TimeZone;
import java.util.concurrent.TimeUnit;

import se.locutus.departuredata.DepartureData;
import se.locutus.departuredata.StopSearchData;
import se.locutus.departuredata.StopSearchData.SingleStopData;
import se.locutus.proto.Ng;
import se.locutus.proto.Ng.LineFilter;
import se.poochoo.VariableValues;
import se.poochoo.VariableValues.Variable;
import se.poochoo.proto.Messages.DataSelector;

import com.google.common.base.Function;
import com.google.common.base.Predicate;
import com.google.common.collect.ImmutableSet;
import com.google.inject.Inject;
import com.google.inject.Provider;

public class Functions {

  private static TimeZone TIMEZONE = TimeZone.getTimeZone("CET");
  private static Date getStartOfDay(Instant now) {
    Calendar cal = new GregorianCalendar(TIMEZONE);
    cal.setTimeInMillis(now.toEpochMilli());
    cal.set(Calendar.HOUR_OF_DAY, 0);
    cal.set(Calendar.MINUTE, 0);
    cal.set(Calendar.SECOND, 0);
    cal.set(Calendar.MILLISECOND, 0);
    return cal.getTime();
  }

  /**
   * Predicate for checking if MetroDepartureData matches a set of departure strings
   * such as "95 Frihamnen".
   */
  public static final class MatchesDepartureString implements Predicate<DepartureData>{
    private final ImmutableSet<String> departureString;
    public MatchesDepartureString(ImmutableSet<String> departureStrings) {
      this.departureString = departureStrings;
    }

    @Override
    public boolean apply(DepartureData data) {
      return departureString.contains(
          String.format("%s %s", data.getLineNumber(), data.getDestination()));
    }
  }
  
  /**
   * Predicate for checking if a DepatureData matches a linefilter in terms of direction and
   * group of line Id.
   */
  public static final class MatchesLineFilter implements Predicate<DepartureData> {
    private final List<LineFilter> lineFilter;
    
    public MatchesLineFilter(List<LineFilter> lineFilter) {
      this.lineFilter = lineFilter;
    }
  
    @Override
    public boolean apply(DepartureData data) {
    	for (LineFilter filter : lineFilter) {
    		if (data.getGroupOfLineId() == filter.getGroupOfLineId()
    				&& data.getJourneyDirection() == filter.getDirectionId()) {
    			return true;
    		}
    	}
    	return false;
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

  /**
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

  /**
   * Function that returns the departure unique name in the format
   * "nn destination".
   */
  public static Function<DepartureData, String> DEPARTURE_NAME =
      new Function<DepartureData, String>() {
        @Override
        public String apply(DepartureData departureData) {
          StringBuilder sb = new StringBuilder(departureData.getLineNumber());
          sb.append(" ");
          sb.append(departureData.getDestination());
          return  sb.toString();
        }
  };

  /**
   * Function that returns the hashcode for the departureData.
   */
  public static Function<DepartureData, Integer> DEPARTURE_DATA_HASH =
      new Function<DepartureData, Integer>() {
        @Override
        public Integer apply(DepartureData departureData) {
          return DEPARTURE_NAME.apply(departureData).hashCode();
        }
  };
  
  /**
   * Function that returns the hashcode for the departureData.
   */
  public static Function<Ng.DepartureData, Integer> DEPARTURE_NG_DATA_HASH =
      new Function<Ng.DepartureData, Integer>() {
        @Override
        public Integer apply(Ng.DepartureData departureData) {
          return departureData.getCanonicalName().hashCode();
        }
  };
  
  /**
   * Function that returns a '' string for the departureData.
   */
  public static Function<Ng.DepartureData, String> DEPARTURE_NG_DATA_STRING =
      new Function<Ng.DepartureData, String>() {
        @Override
        public String apply(Ng.DepartureData departureData) {
          return "'" + departureData.getCanonicalName() + "'";
        }
  };

  /**
   * Function that returns the amount of seconds until departure.
   * 1. In the case of the departure time being absolute e.g. "11:05" we just diff that 
   *    to the current time.
   * 2. In the case of the departure time being relative e.g. "10 min", we take into account when the
   *    data was loaded: MinutesInFuture - TimeSinceDataWasLoaded.
   */
  public static class SecondsUntilDepartureFunction
      implements Function<DepartureData, Long> {
    private final DateFormat HHMM;

    private final java.time.Clock clock;
    private final SecondsSinceLoaded secondsSinceLoaded;

    @Inject
    public SecondsUntilDepartureFunction(java.time.Clock clock, SecondsSinceLoaded secondsSinceLoaded) {
      this.clock = clock;
      this.secondsSinceLoaded = secondsSinceLoaded;
      HHMM = new SimpleDateFormat("HH:mm");
    }

    private Long secondsUntilDeparture(DepartureData data) throws ParseException {
      String displayTime = data.getDisplayTime();
      if (displayTime.equals("Nu")) {
        return 0l;
      }
      if (displayTime.endsWith(" min")) {
        // relative time, take into account the current clock when calculating the amount of seconds left.
        int minutes = Integer.parseInt(displayTime.split(" ")[0]);
        return TimeUnit.MINUTES.toSeconds(minutes) - secondsSinceLoaded.apply(data);
      }
      if (displayTime.contains(":")) {
        Instant now = clock.instant();
        Instant parsedOrginal = HHMM.parse(displayTime).toInstant();
        Date startOfDay = getStartOfDay(now);
        Instant parsed = parsedOrginal.plusMillis(
            startOfDay.getTime() + TIMEZONE.getOffset(now.toEpochMilli()));
        if (parsed.isBefore(now)) {
          // This is a special case, if current time is 23:55 and the parsed time is 00:05
          // we append one day to the parsed timestamp to make sure we return a time in the future.
          parsed = parsed.plus(Duration.ofDays(1));
        }
        return ChronoUnit.SECONDS.between(now, parsed);
      }
      throw new IllegalArgumentException("Invalid displayTime " + displayTime);
    }

    @Override
    public Long apply(DepartureData data) {
      if (data.getExpectedDateTime() != null) {
        return ChronoUnit.SECONDS.between(
            clock.instant(), ((DepartureData) data).getExpectedDateTime());
      }
      try {
        return secondsUntilDeparture(data);
      } catch (ParseException e) {
        throw new RuntimeException(e);
      }
    }
  };

  /**
   * Function that returns the number of seconds since data was loaded.
   */
  public static class SecondsSinceLoaded
      implements Function<DepartureData, Long> {
    private final java.time.Clock clock;
    @Inject
    public SecondsSinceLoaded(java.time.Clock clock) {
      this.clock = clock;
    }

    @Override
    public Long apply(DepartureData data) {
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

  /**
   * Wraps a VariableValue in a provider.
   */
  public static class VariableValueProvider implements Provider<Integer> {
    private final Variable variable;

    public VariableValueProvider(Variable variable) {
      this.variable = variable;
    }

    @Override
    public Integer get() {
      return VariableValues.getCurrentScoreFor(variable);
    }
  }

  /**
   * Comparator for sorting StopSearchData.SingleStopData by name.
   * We prefer fully qualified names such as "Kista centrum (Stockholm)".
   */
  public static final Comparator<StopSearchData.SingleStopData> NAME_SORT_COMPARATOR =
      new Comparator<StopSearchData.SingleStopData>() {
        private int scoreName(String name) {
          int score = name.length();
          if (name.toUpperCase().equals(name)) {
            score -= 100;
          }
          if (name.contains("(")) {
            score += 5;
          }
          return score;
        }
        @Override
        public int compare(SingleStopData o1, SingleStopData o2) {
          return scoreName(o2.getName()) - scoreName(o1.getName());
        }
  };
}
