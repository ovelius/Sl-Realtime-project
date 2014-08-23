package se.locutus.testing;

import static org.junit.Assert.assertEquals;

import java.time.Instant;

import org.junit.Test;

import se.locutus.testing.util.TestClock;
import se.locutus.util.TimedDataSample;

public class TimedDataSampleTest {
  private final TestClock clock = new TestClock(Instant.ofEpochMilli(0));
  @Test
  public void testAddAndCollect() {
    TimedDataSample data = new TimedDataSample(clock, 5, 1000);
    data.collect(1.0);
    data.collect(1.0);
    assertEquals(1.0, data.getCurrentAverage(), 0.01);
    assertEquals(2, data.getCurrentCount());
    clock.tickMillis(1001);
    data.collect(0.5);
    assertEquals(1, data.getCurrentCount());
    assertEquals(0.5, data.getCurrentAverage(), 0.01);

    assertEquals(1.0, data.getFirstSample().value, 0.01);

    clock.tickMillis(1001);
    assertEquals(1, data.getCurrentCount());
    data.collect(1.0);
  }
}
