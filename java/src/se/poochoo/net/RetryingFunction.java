package se.poochoo.net;

import static java.lang.annotation.ElementType.FIELD;
import static java.lang.annotation.ElementType.METHOD;
import static java.lang.annotation.ElementType.PARAMETER;
import static java.lang.annotation.RetentionPolicy.RUNTIME;

import java.lang.annotation.Retention;
import java.lang.annotation.Target;
import java.time.Clock;

import se.locutus.util.ExceptionTracker;
import se.locutus.util.TimedDataSample;
import se.poochoo.Statistics;

import com.google.common.base.Function;
import com.google.common.base.Throwables;
import com.google.inject.BindingAnnotation;
import com.google.inject.Inject;
import com.google.inject.Provider;

public class RetryingFunction<K, V> implements Function<K, V> {
  @BindingAnnotation
  @Target({FIELD, PARAMETER, METHOD})
  @Retention(RUNTIME)
  public @interface RetryAttemps { }

  private final Function<K, V> inner;
  private final Provider<Integer> retries;
  private final TimedDataSample minuteSamples;

  @Inject
  public RetryingFunction(
      @DataLoaderBackend Function<K, V> inner,
      @RetryAttemps Provider<Integer> retries,
      Clock clock) {
    this.inner = inner;
    this.retries = retries;
    // Samples over one minute, 120 minutes in total.
    this.minuteSamples = new TimedDataSample(clock, 120, 1000 * 60);
  }

  @Override
  public V apply(K key) {
    Throwable lastThrowable = new RuntimeException("Unknown error");
    for (int attempt = 0; attempt < retries.get() + 1; attempt++) {
      try {
        return inner.apply(key);
      } catch (Exception e) {
        ExceptionTracker.reportException(e);
        Statistics.report(getClass(), "RetryingFunctionFailures");
        lastThrowable = e;
      }
    }
    throw Throwables.propagate(lastThrowable);
  }

  public TimedDataSample getMinuteSamples() {
    return minuteSamples;
  }
}
