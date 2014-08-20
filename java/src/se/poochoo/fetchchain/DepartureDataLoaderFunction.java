package se.poochoo.fetchchain;

import java.net.URI;
import java.net.URISyntaxException;
import java.time.Clock;

import se.locutus.departuredata.StopDepartureData;
import se.locutus.util.Debug;
import se.poochoo.net.DataLoader;

import com.google.common.base.Function;
import com.google.common.base.Throwables;
import com.google.inject.Inject;

public class DepartureDataLoaderFunction implements Function<Integer, StopDepartureData> {
  private final Clock clock;
  private final Function<URI, String> loader;

  @Inject
  public DepartureDataLoaderFunction(Clock clock,
      @DataLoader Function<URI, String> loader) {
    this.clock = clock;
    this.loader = loader;
  }

  private String getData(Integer sid) {
    try {
      return loader.apply(new URI(StopDepartureData.buildUri(sid)));
    } catch (URISyntaxException e) {
      Throwables.propagate(e);
      return null;
    }
  }

  @Override
  public StopDepartureData apply(Integer sid) {
    long start = clock.millis();
    String data = getData(sid);
    long elapsedInMs = clock.millis() - start;
    Debug.printFormat(getClass(), "HTTP data loaded in %s millis", elapsedInMs);
    StopDepartureData stopDepartureData =
        new StopDepartureData(clock, sid, data);
    return stopDepartureData;
  }
}
