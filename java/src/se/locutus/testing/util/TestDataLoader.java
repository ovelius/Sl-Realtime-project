package se.locutus.testing.util;

import java.net.URI;
import java.util.List;

import se.locutus.GenericDataLoadingCache;
import se.locutus.departuredata.StopDepartureData;
import se.locutus.util.Debug;

import com.google.common.base.Function;
import com.google.common.base.Preconditions;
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

  public void addResponseFile(String fileName) {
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
