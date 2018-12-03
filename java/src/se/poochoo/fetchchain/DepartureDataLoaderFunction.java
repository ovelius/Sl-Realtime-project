package se.poochoo.fetchchain;

import java.net.URI;
import java.net.URISyntaxException;
import java.time.Clock;

import se.locutus.GenericDataLoadingCache;
import se.locutus.departuredata.MetroDepartureRecycleHack;
import se.locutus.departuredata.StopDepartureData;
import se.poochoo.Statistics;
import se.poochoo.StopPopularity;
import se.poochoo.function.Functions.SecondsUntilDepartureFunction;
import se.poochoo.net.DataLoader;

import com.google.common.base.Function;
import com.google.common.base.Predicates;
import com.google.common.base.Throwables;
import com.google.inject.Inject;
import com.google.inject.Provider;

public class DepartureDataLoaderFunction implements Function<Integer, StopDepartureData> {
  private final Clock clock;
  private final Function<URI, String> loader;
  private final Provider<GenericDataLoadingCache<Integer, StopDepartureData>> cacheProvider;
  private final MetroDepartureRecycleHack metroDepartureRecycleHack;
  private final SecondsUntilDepartureFunction secondsUntilDepartureFunction;
  private final StopPopularity stopPopularity;

  @Inject
  public DepartureDataLoaderFunction(Clock clock,
      @DataLoader Function<URI, String> loader,
      Provider<GenericDataLoadingCache<Integer, StopDepartureData>> cacheProvider,
      MetroDepartureRecycleHack metroDepartureRecycleHack,
      SecondsUntilDepartureFunction secondsUntilDepartureFunction,
      StopPopularity stopPopularity) {
    this.clock = clock;
    this.loader = loader;
    this.cacheProvider = cacheProvider;
    this.metroDepartureRecycleHack = metroDepartureRecycleHack;
    this.secondsUntilDepartureFunction = secondsUntilDepartureFunction;
    this.stopPopularity = stopPopularity;
  }

  private String getData(Integer sid) {
    try {
      stopPopularity.reportPromotedPopularity(sid);
      return loader.apply(new URI(StopDepartureData.buildUri(sid)));
    } catch (URISyntaxException e) {
      Throwables.propagate(e);
      return null;
    }
  }

  @Override
  public StopDepartureData apply(Integer sid) {
    String data = getData(sid);
    StopDepartureData previousDepartureData = 
        cacheProvider.get().getIfValid(
            sid, Predicates.<StopDepartureData>alwaysFalse());
    StopDepartureData stopDepartureData =
        new StopDepartureData(
            clock,
            sid,
            data,
            secondsUntilDepartureFunction,
            metroDepartureRecycleHack,
            previousDepartureData);
    Statistics.report(getClass(), "StopDataCreated");
    return stopDepartureData;
  }
}
