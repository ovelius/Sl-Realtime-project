package se.locutus.util;

public class Clock {

  @Deprecated
  public static long currentTimeMillis() {
    return timeForTest == null ? System.currentTimeMillis() : timeForTest;
  }

  private static  Long timeForTest = null;
  public static void setTimeForTest(Long time) {
    timeForTest = time;
  }
  public static void reset() {
    timeForTest = null;
  }
}
