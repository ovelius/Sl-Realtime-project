package se.poochoo;

import se.locutus.Autocomplete;
import se.locutus.GenericDataLoadingCache;
import se.locutus.PositionMappingProvider;
import se.locutus.RequestMessage;
import se.locutus.departuredata.StopDepartureData;
import se.poochoo.fetchchain.FunctionChain;
import se.poochoo.proto.Messages.SmartRequest;

import com.google.inject.AbstractModule;
import com.google.inject.Key;
import com.google.inject.Scopes;
import com.google.inject.TypeLiteral;
import com.google.inject.servlet.RequestScoped;
import com.google.inject.util.Providers;
import com.google.protobuf.GeneratedMessage;
import com.google.protobuf.GeneratedMessageV3;

public class PooChooModule extends AbstractModule {
  @Override
  protected void configure() {
    bind(Key.get(GeneratedMessageV3.class, RequestMessage.class))
        .toProvider(SmartRequestProviders.GenericMessageProvider.class)
        .in(RequestScoped.class);
    bind(SmartRequest.class).toProvider(
        SmartRequestProviders.SmartRequestProvider.class)
        .in(RequestScoped.class);;
    bind(RequestDistanceCache.class).in(RequestScoped.class);
    bind(GeneratedMessageV3.class).toProvider(
        SmartResponseProvider.class);

    bind(Autocomplete.class).in(Scopes.SINGLETON);
    bind(PositionMappingProvider.class)
        .to(Autocomplete.class).in(Scopes.SINGLETON);

   bind(new TypeLiteral<GenericDataLoadingCache<Integer, StopDepartureData>>() {})
        .toProvider(FunctionChain.DepartureCacheProvider.class)
        .in(Scopes.SINGLETON);
  }
}
