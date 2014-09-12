package se.poochoo;

import se.locutus.Autocomplete;
import se.locutus.GenericDataLoadingCache;
import se.locutus.PositionMappingProvider;
import se.locutus.RequestMessage;
import se.locutus.departuredata.StopDepartureData;
import se.poochoo.fetchchain.FunctionChain;
import se.poochoo.proto.Messages.SelectionDeviceData.Position;
import se.poochoo.proto.Messages.SmartRequest;

import com.google.inject.AbstractModule;
import com.google.inject.Key;
import com.google.inject.Scopes;
import com.google.inject.TypeLiteral;
import com.google.protobuf.GeneratedMessage;

public class PooChooModule extends AbstractModule {
  @Override
  protected void configure() {
    bind(Key.get(GeneratedMessage.class, RequestMessage.class))
        .toProvider(SmartRequestProviders.GenericMessageProvider.class);
    bind(SmartRequest.class).toProvider(
        SmartRequestProviders.SmartRequestProvider.class);
    bind(Position.class)
        .toProvider(RequestDistanceCache.class);
    bind(GeneratedMessage.class).toProvider(
        SmartResponseProvider.class);

    bind(Autocomplete.class).in(Scopes.SINGLETON);
    bind(PositionMappingProvider.class)
        .to(Autocomplete.class).in(Scopes.SINGLETON);


    bind(new TypeLiteral<GenericDataLoadingCache<Integer, StopDepartureData>>() {})
        .toProvider(FunctionChain.DepartureCacheProvider.class)
        .in(Scopes.SINGLETON);
  }
}
