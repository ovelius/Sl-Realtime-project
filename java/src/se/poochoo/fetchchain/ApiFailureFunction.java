package se.poochoo.fetchchain;

import java.util.concurrent.atomic.AtomicInteger;

import se.locutus.departuredata.StopDepartureData;

import com.google.inject.Singleton;

/*
 * Samples exceptions given when loading data to figure out if the SL API is down.
 */
@Singleton
public class ApiFailureFunction extends AbstractChainedFunction<Integer, StopDepartureData> {
  private static final int SAMPLE_SIZE = 70;

  private final AtomicInteger sampleCount = new AtomicInteger();
  private final AtomicInteger success = new AtomicInteger();
  private final AtomicInteger failures = new AtomicInteger();

  private double currentFailureRate = 0.0;

  @Override
  public StopDepartureData apply(Integer key) {
    try {
      StopDepartureData data = inner.apply(key);
      success.incrementAndGet();
      if (sampleCount.incrementAndGet() > SAMPLE_SIZE) {
        calculcateSample();
      }
      return data;
    } catch (Exception e) {
      failures.incrementAndGet();
      if (sampleCount.incrementAndGet() > SAMPLE_SIZE) {
        calculcateSample();
      }
      throw e;
    }
  }

  private synchronized void calculcateSample() {
    if (sampleCount.get() >= SAMPLE_SIZE) {
      currentFailureRate = failures.doubleValue() / sampleCount.doubleValue();
      sampleCount.set(0);
      success.set(0);
      failures.set(0);
    }
  }

  public int getSampleSize() {
    return SAMPLE_SIZE;
  }

  /**
   * Return the current failure ratio.
   */
  public double getCurrentFailureRate() {
    return this.currentFailureRate;
  }

  /**
   * Returns the current failure ratio as a rounded percentage.
   */
  public int getFailureRatioAsPercentage() {
    return (int) (this.currentFailureRate * 100.0);
  }

  /**
   * Returns true if we think the API is having an outage.
   * @return
   */
  public boolean hasOutage() {
    return currentFailureRate >= 0.2;
  }

  public String getErrorMessage() {
    return String.format(
        "We are currently experiencing a %s%% error rate in our attempts to load data from SL.",
        getFailureRatioAsPercentage());
  }
}
