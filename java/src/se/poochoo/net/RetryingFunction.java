package se.poochoo.net;

import static java.lang.annotation.ElementType.FIELD;
import static java.lang.annotation.ElementType.METHOD;
import static java.lang.annotation.ElementType.PARAMETER;
import static java.lang.annotation.RetentionPolicy.RUNTIME;

import java.lang.annotation.Retention;
import java.lang.annotation.Target;
import java.net.URI;

import se.locutus.util.ExceptionTracker;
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

  public RetryingFunction(
      @DataLoaderBackend Function<K, V> inner,
      @RetryAttemps Provider<Integer> retries) {
    this.inner = inner;
    this.retries = retries;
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

  public static class RetryingHttpLoaderProvider implements Provider<Function<URI, String>> {
    @Inject
    @DataLoaderBackend
    private Function<URI, String> inner;
    @Inject
    @RetryAttemps
    Provider<Integer> retries;

    @Override
    public Function<URI, String> get() {
      return new RetryingFunction<URI, String>(inner, retries);
    }
  }
}
