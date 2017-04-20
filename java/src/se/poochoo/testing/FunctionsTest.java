package se.poochoo.testing;

import static org.junit.Assert.assertEquals;

import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.concurrent.TimeUnit;

import org.junit.Test;

import se.locutus.departuredata.StopSearchData.SingleStopData;
import se.locutus.testing.util.TestUtil;
import se.poochoo.function.Functions;
import se.poochoo.function.Functions.SecondsSinceLoaded;

import com.google.common.collect.Lists;

public class FunctionsTest {
  private static DateFormat HHMM = new SimpleDateFormat("HH:mm");

  @Test
  public void testHourMinuteFormat() throws Exception {
    Date date = HHMM.parse("11:00");
    Clock clock = Clock.fixed(Instant.ofEpochMilli(date.getTime()), ZoneId.systemDefault());
    Functions.HoursMinuteFormat hhmm =
        new Functions.HoursMinuteFormat(clock);
    assertEquals("11:00", hhmm.apply(59L));
    assertEquals("11:01", hhmm.apply(60L));
    assertEquals("11:02", hhmm.apply(120L));
    assertEquals("12:00", hhmm.apply(60L * 60L));
  }

  @Test
  public void testSecondsLeft() throws Exception {
    // Clock to five hours after epoch.
    Clock clock = Clock.fixed(Instant.ofEpochSecond(
        TimeUnit.HOURS.toSeconds(5)), ZoneId.systemDefault());
    Functions.SecondsUntilDepartureFunction function =
        new Functions.SecondsUntilDepartureFunction(clock, new SecondsSinceLoaded(clock));
    // Time parsing will use CET.
    assertEquals((Long)0L, 
        function.apply(TestUtil.departureDataWithDisplayTime("06:00", function, clock)));
    assertEquals((Long)60L, 
        function.apply(TestUtil.departureDataWithDisplayTime("06:01", function, clock)));
    assertEquals((Long)0L, 
        function.apply(TestUtil.departureDataWithDisplayTime("Nu", function, clock)));

    // Clock to 30 days after epoch.
    clock = Clock.fixed(Instant.ofEpochSecond(
        TimeUnit.DAYS.toSeconds(30)), ZoneId.systemDefault());
    function = new Functions.SecondsUntilDepartureFunction(clock, new SecondsSinceLoaded(clock));
    assertEquals((Long)0L, 
        function.apply(TestUtil.departureDataWithDisplayTime("01:00", function, clock)));
    assertEquals((Long)60L, 
        function.apply(TestUtil.departureDataWithDisplayTime("01:01", function, clock)));
    assertEquals((Long)0L, 
        function.apply(TestUtil.departureDataWithDisplayTime("Nu", function, clock)));
  }

  @Test
  public void testSecondsLeftMinutes() throws Exception {
    // Clock to five hours after epoch.
    Clock clock = Clock.fixed(Instant.ofEpochSecond(
        TimeUnit.HOURS.toSeconds(5)), ZoneId.systemDefault());
    Functions.SecondsUntilDepartureFunction function =
        new Functions.SecondsUntilDepartureFunction(clock, new SecondsSinceLoaded(clock));
    // Time parsing will use CET.
    assertEquals((Long)600L, 
        function.apply(TestUtil.departureDataWithDisplayTime("10 min", clock.instant(), function, clock)));
    Instant thirtySecondsEarlier = clock.instant().minus(Duration.ofSeconds(30));
    assertEquals((Long)570L, 
        function.apply(TestUtil.departureDataWithDisplayTime("10 min", thirtySecondsEarlier, function, clock)));
    Instant fiveMinutesEarlier = clock.instant().minus(Duration.ofMinutes(5));
    assertEquals((Long)300L, 
        function.apply(TestUtil.departureDataWithDisplayTime("10 min", fiveMinutesEarlier, function, clock)));
  }

  @Test
  public void testSingleStopDataSorting() throws Exception {
    ArrayList<SingleStopData> items = Lists.newArrayList(
        TestUtil.singleStopData("KISTA"),
        TestUtil.singleStopData("KIS"),
        TestUtil.singleStopData("KIS"),
        TestUtil.singleStopData("Kista centrum (bla)"),
        TestUtil.singleStopData("Kista super duper uber"));
    Collections.sort(items, Functions.NAME_SORT_COMPARATOR);
    assertEquals("Kista centrum (bla)", items.get(0).getName());
    assertEquals("Kista super duper uber", items.get(1).getName());
    assertEquals("KISTA", items.get(2).getName());
    assertEquals("KIS", items.get(3).getName());
    assertEquals("KIS", items.get(4).getName());
  }
}
