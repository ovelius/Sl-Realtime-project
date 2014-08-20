package se.poochoo.testing;

import static org.junit.Assert.assertEquals;

import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Date;

import org.junit.Test;

import se.locutus.util.Functions;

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
}
