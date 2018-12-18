package se.poochoo.fetchchain;

import java.time.Clock;
import java.util.concurrent.TimeUnit;

import se.locutus.departuredata.StopDepartureData;
import se.locutus.util.TimedDataSample;
import se.poochoo.Statistics;

import com.google.common.base.Stopwatch;
import com.google.common.base.Throwables;
import com.google.inject.Inject;
import com.google.inject.Singleton;

@Singleton
public class LoadTimeReporterFunction
    extends AbstractChainedFunction<Integer, StopDepartureData> {
  private static final long HOUR = 60*60*1000;
  private static final long MINUTE = 60*1000;
  private final TimedDataSample minuteSamples;
  private final TimedDataSample hourSamples;

  @Inject
  public LoadTimeReporterFunction(Clock clock) {
    // Samples over one minute, 120 minutes in total.
    minuteSamples = new TimedDataSample(clock, 120, MINUTE);
    // Samples for one hour, 24 hours.
    hourSamples = new TimedDataSample(clock, 24, HOUR);
  }

  @Override
  public StopDepartureData apply(Integer sid) {
    Stopwatch watch = Stopwatch.createStarted();
    StopDepartureData data = null;
    try {
      data = inner.apply(sid);
    } catch (Exception e) {
      Statistics.report(getClass(), "ExceptionLoading_" + e.getClass() + "_" +  sid);
      Throwables.propagate(e);
    }
    watch.stop();
    double millisSpent = watch.elapsed(TimeUnit.MILLISECONDS);
    minuteSamples.collect(millisSpent);
    hourSamples.collect(millisSpent);
    return data;
  }

  public TimedDataSample getMinuteSamples() {
    return minuteSamples;
  }

  public TimedDataSample getHourSamples() {
    return hourSamples;
  }
}
