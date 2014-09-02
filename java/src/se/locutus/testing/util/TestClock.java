package se.locutus.testing.util;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;

import com.google.inject.Singleton;

@Singleton
public class TestClock extends java.time.Clock {
  private Instant instant = Instant.now();

  public TestClock() {
    this.instant = Clock.systemUTC().instant();
  }

  public TestClock(Instant instant) {
    this.instant = instant;
  }

  public void tickMillis(long millis) {
    instant = Instant.ofEpochMilli(instant.toEpochMilli() + millis);
  }

  @Override
  public ZoneId getZone() {
    return ZoneId.systemDefault();
  }

  @Override
  public Instant instant() {
    return instant;
  }

  @Override
  public Clock withZone(ZoneId arg0) {
    return Clock.system(arg0);
  }

  public void setInstant(Instant instant) {
    this.instant = instant;
  }
}
