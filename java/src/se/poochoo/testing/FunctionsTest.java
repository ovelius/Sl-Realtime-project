package se.poochoo.testing;

import static org.junit.Assert.assertEquals;

import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

import org.junit.Test;

import se.locutus.testing.util.TestUtil;
import se.locutus.util.Functions;

public class FunctionsTest {

  private static DateFormat HHMM = new SimpleDateFormat("HH:mm", Locale.JAPAN);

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
        new Functions.SecondsUntilDepartureFunction(clock);
    // Time parsing will use CET.
    assertEquals((Long)0L, 
        function.apply(TestUtil.departureDataWithDisplayTime("06:00")));
    assertEquals((Long)60L, 
        function.apply(TestUtil.departureDataWithDisplayTime("06:01")));
    assertEquals((Long)0L, 
        function.apply(TestUtil.departureDataWithDisplayTime("Nu")));
  }
}
