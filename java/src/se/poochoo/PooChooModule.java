package se.poochoo;

import java.sql.Connection;

import se.locutus.GenericDataLoadingCache;
import se.locutus.db.PositionQuery;
import se.locutus.db.SQLWrapper;
import se.locutus.departuredata.StopDepartureData;
import se.poochoo.fetchchain.FunctionChain;
import se.poochoo.net.HttpLoaderModule;
import se.poochoo.proto.Messages.SmartRequest;
import se.poochoo.proto.Messages.SmartResponse;

import com.google.inject.AbstractModule;
import com.google.inject.Scopes;
import com.google.inject.TypeLiteral;

public class PooChooModule extends AbstractModule {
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
     install(new HttpLoaderModule());
  }
}
