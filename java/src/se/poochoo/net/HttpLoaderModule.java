package se.poochoo.net;

import java.net.URI;

import se.poochoo.VariableValues.Variable;
import se.poochoo.function.Functions;
import se.poochoo.net.RetryingFunction.RetryingHttpLoaderProvider;

import com.google.common.base.Function;
import com.google.inject.AbstractModule;
import com.google.inject.Key;
import com.google.inject.TypeLiteral;

public class HttpLoaderModule extends AbstractModule {
  public static final Key<Function<URI, String>> HTTP_LOADER_KEY =
      Key.get(new TypeLiteral<Function<URI, String>>() {},
              DataLoader.class);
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
    bind(HTTP_LOADER_KEY).toProvider(RetryingHttpLoaderProvider.class);
  }
}
