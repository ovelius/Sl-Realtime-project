package se.poochoo;

import java.net.URI;
import java.sql.Connection;

import se.locutus.GenericDataLoadingCache;
import se.locutus.db.PositionQuery;
import se.locutus.db.SQLWrapper;
import se.locutus.departuredata.StopDepartureData;
import se.locutus.util.Functions;
import se.poochoo.VariableValues.Variable;
import se.poochoo.fetchchain.FunctionChain;
import se.poochoo.net.ConnectionPooledHttpDataLoader;
import se.poochoo.net.DataLoader;
import se.poochoo.net.DataLoaderBackend;
import se.poochoo.net.RetryingFunction;
import se.poochoo.net.RetryingFunction.RetryingHttpLoaderProvider;
import se.poochoo.proto.Messages.SmartRequest;
import se.poochoo.proto.Messages.SmartResponse;

import com.google.common.base.Function;
import com.google.inject.AbstractModule;
import com.google.inject.Key;
import com.google.inject.Scopes;
import com.google.inject.TypeLiteral;

public class PooChooModule extends AbstractModule {

  private static final Key<Function<URI, String>> HTTP_LOADER_KEY =
      Key.get(new TypeLiteral<Function<URI, String>>() {},
              DataLoader.class);
  private static final Key<Function<URI, String>> HTTP_BACKEND_KEY =
      Key.get(new TypeLiteral<Function<URI, String>>() {},
              DataLoaderBackend.class);

  @Override
  protected void configure() {
    bind(SmartRequest.class).toProvider(
        SmartRequestProviders.SmartRequestProvider.class);
    bind(SmartResponse.class).toProvider(
        SmartResponseProvider.class);

    bind(PositionQuery.class).in(Scopes.SINGLETON);
    bind(SQLWrapper.class).asEagerSingleton();
    bind(Connection.class).toProvider(SQLWrapper.class);

    bind(new TypeLiteral<GenericDataLoadingCache<Integer, StopDepartureData>>() {})
        .toProvider(FunctionChain.DepartureCacheProvider.class)
        .in(Scopes.SINGLETON);

    // Bind HTTP loader backend.
    bind(HTTP_BACKEND_KEY).to( //SimpleHttpDataLoader.class is an option.
        ConnectionPooledHttpDataLoader.class);
    bind(Key.get(Integer.class, RetryingFunction.RetryAttemps.class)).toProvider(
        new Functions.VariableValueProvider(Variable.HTTP_RETRIES));
    bind(HTTP_LOADER_KEY).toProvider(RetryingHttpLoaderProvider.class);
   }
}
