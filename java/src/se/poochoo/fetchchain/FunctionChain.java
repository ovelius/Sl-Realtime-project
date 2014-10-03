package se.poochoo.fetchchain;

import java.time.Clock;
import java.time.Duration;

import se.locutus.GenericDataLoadingCache;
import se.locutus.departuredata.StopDepartureData;

import com.google.common.base.Function;
import com.google.inject.Inject;
import com.google.inject.Provider;
import com.google.inject.Singleton;

@Singleton
public class FunctionChain implements Function<Integer, StopDepartureData> {
  private final AbstractChainedFunction<Integer, StopDepartureData> chain;

  @Inject
  public FunctionChain(
      DepartureDataLoaderFunction loaderFunction,
      LoadTimeReporterFunction loadTimeFunction,
      StopTrafficTypeAnnotatorFunction stopTrafficTypeFunction,
      ApiFailureFunction apiFailureFunction) {
    chain = apiFailureFunction
        .chain(stopTrafficTypeFunction
            .chain(loadTimeFunction
                .chain(loaderFunction))); // Leaf.
  }

  @Override
  public StopDepartureData apply(Integer key) {
    return chain.apply(key);
  }

  @Singleton
  public static final class DepartureCacheProvider implements Provider<GenericDataLoadingCache<Integer, StopDepartureData>> {
    private final long LOCK_TIME_MILLIS = Duration.ofSeconds(5).toMillis();
    private final long CACHE_TIME_MILLIS = Duration.ofHours(1).toMillis();
    @Inject
    private FunctionChain functionChain;
    @Inject
    private Clock clock;

    @Override
    public GenericDataLoadingCache<Integer, StopDepartureData> get() {
      return new GenericDataLoadingCache<Integer, StopDepartureData>(
          LOCK_TIME_MILLIS, CACHE_TIME_MILLIS, functionChain, clock);
    }
  }
}
