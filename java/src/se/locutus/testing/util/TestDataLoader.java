package se.locutus.testing.util;

import java.net.URI;
import java.util.List;

import se.locutus.GenericDataLoadingCache;
import se.locutus.db.PositionMapping;
import se.locutus.departuredata.StopDepartureData;
import se.locutus.util.Debug;

import com.google.common.base.Function;
import com.google.common.base.Preconditions;
import com.google.common.base.Predicates;
import com.google.common.base.Throwables;
import com.google.common.collect.Lists;
import com.google.inject.Inject;
import com.google.inject.Singleton;

@Singleton
public class TestDataLoader implements Function<URI, String> {
  @Inject
  private TestClock clock;
  @Inject
  private GenericDataLoadingCache<Integer, StopDepartureData> cache;

  private final List<String> nextFromFile = Lists.newArrayList();

  public void loadDefaultResultsAndClearCache() {
    loadSingle(9302, "./testdata/realtimedepartures9302-ng.json");
    loadSingle(1002, "./testdata/realtimedepartures1002-ng.json");
    loadSingle(9162, "./testdata/realtimedepartures9162-ng.json");   
  }
  
  private void loadSingle(int sid, String file){
    Preconditions.checkState(new PositionMapping(sid).isInitialized(),
        "Could not load mapping with sid %s, is it in the DB?", sid);
    addResponseFileAndClearCache(file);
    StopDepartureData data = cache.get(sid, Predicates.<StopDepartureData>alwaysTrue());
    Preconditions.checkState(!data.getDepartureData().isEmpty(),
        "No departure data loaded for %s ", sid);
  }
  
  public void addResponseFileAndClearCache(String fileName) {
    cache.clear();
    nextFromFile.add(fileName);
  }

  public boolean hasResponses() {
    return !nextFromFile.isEmpty();
  }

  @Override
  public String apply(URI arg0) {
    Preconditions.checkState(!nextFromFile.isEmpty(),
        "No responses available to load %s", arg0);
    try {
      String name = nextFromFile.remove(0);
      clock.setInstant(TestUtil.instantFromLastUpdateTimeOf(name));
      Debug.printFormat(getClass(), "Setting time to %s", clock.instant());
      Debug.printFormat(getClass(), "Loading response from %s", name);
      return TestUtil.fileContents(name);
    } catch (Exception e) {
      Throwables.propagate(e);
      return null;
    }
  }
}
