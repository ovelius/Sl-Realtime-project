package se.poochoo;

import java.net.URI;

import se.locutus.GenericDataLoadingCache;
import se.locutus.db.PositionCache;
import se.locutus.db.PositionQuery;
import se.locutus.departuredata.StopDepartureData;
import se.poochoo.fetchchain.FunctionChain;
import se.poochoo.net.ConnectionPooledHttpDataLoader;
import se.poochoo.net.DataLoader;
import se.poochoo.proto.Messages.SmartRequest;
import se.poochoo.proto.Messages.SmartResponse;

import com.google.common.base.Function;
import com.google.inject.AbstractModule;
import com.google.inject.Key;
import com.google.inject.TypeLiteral;

public class PooChooModule extends AbstractModule {

  private static final Key<Function<URI, String>> HTTP_LOADER_KEY =
      Key.get(new TypeLiteral<Function<URI, String>>() {},
              DataLoader.class);

  @Override
  protected void configure() {
   bind(SmartRequest.class).toProvider(
       SmartRequestProviders.SmartRequestProvider.class);
   bind(SmartResponse.class).toProvider(
       SmartResponseProvider.class);
   PositionQuery positionQuery = new PositionQuery(new PositionCache());
   bind(PositionQuery.class).toInstance(positionQuery);

   bind(new TypeLiteral<GenericDataLoadingCache<Integer, StopDepartureData>>() {})
       .toProvider(FunctionChain.DepartureCacheProvider.class);

   bind(HTTP_LOADER_KEY).to(ConnectionPooledHttpDataLoader.class);
   //ConnectionPooledHttpDataLoader
   }
}
