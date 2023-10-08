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

  
  public static final class DepartureCacheProvider implements Provider<GenericDataLoadingCache<Integer, StopDepartureData>> {
    private final long LOCK_TIME_MILLIS = Duration.ofSeconds(5).toMillis();
    private final long CACHE_TIME_MILLIS = Duration.ofHours(1).toMillis();

    private final FunctionChain functionChain;
    private final Clock clock;

    @Inject
    public DepartureCacheProvider(Clock clock, FunctionChain functionChain) {
      this.clock = clock;
      this.functionChain = functionChain;
    }
    
    // Called twice in tests?
    private static GenericDataLoadingCache<Integer, StopDepartureData> singleton;

    @Override
    public GenericDataLoadingCache<Integer, StopDepartureData> get() {
      if (singleton == null) {
		singleton = new GenericDataLoadingCache<Integer, StopDepartureData>(
          LOCK_TIME_MILLIS, CACHE_TIME_MILLIS, functionChain, clock);
	  }
      return singleton;
    }
  }
}
