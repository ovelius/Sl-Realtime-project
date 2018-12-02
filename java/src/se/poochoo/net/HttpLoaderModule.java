package se.poochoo.net;

import java.net.URI;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;

import se.locutus.util.DepartureStatistics;
import se.poochoo.VariableValues.Variable;
import se.poochoo.function.Functions;

import com.google.common.base.Function;
import com.google.inject.AbstractModule;
import com.google.inject.Key;
import com.google.inject.Scopes;
import com.google.inject.TypeLiteral;

public class HttpLoaderModule extends AbstractModule {
  private final int THREAD_COUNT = 30;

  public static final Key<Function<URI, String>> HTTP_LOADER_KEY =
      Key.get(new TypeLiteral<Function<URI, String>>() {},
              DataLoader.class);
  public static final Key<RetryingFunction<URI, String>> RETRYING_FUNCTION_KEY =
      Key.get(new TypeLiteral<RetryingFunction<URI, String>>() {});
  private static final Key<Function<URI, String>> HTTP_BACKEND_KEY =
      Key.get(new TypeLiteral<Function<URI, String>>() {},
              DataLoaderBackend.class);

  @Override
  protected void configure() {
    // Bind HTTP loader backend.
    bind(HTTP_BACKEND_KEY).to(
        //SimpleHttpDataLoader.class is another option.
        ConnectionPooledHttpDataLoader.class);
    bind(Key.get(Integer.class, RetryingFunction.RetryAttemps.class))
        .toProvider(new Functions.VariableValueProvider(Variable.HTTP_RETRIES));
    bind(RETRYING_FUNCTION_KEY).in(Scopes.SINGLETON);
    bind(HTTP_LOADER_KEY).to(RETRYING_FUNCTION_KEY);

    // TODO: Move this somewhere else.
    bind(DepartureStatistics.class).toProvider(DepartureStatistics.ENABLED_PROVIDER).in(Scopes.SINGLETON);
    ScheduledExecutorService executor = Executors.newScheduledThreadPool(THREAD_COUNT);
    bind(ExecutorService.class).toInstance(executor);
    bind(ScheduledExecutorService.class).toInstance(executor);
  }
}
