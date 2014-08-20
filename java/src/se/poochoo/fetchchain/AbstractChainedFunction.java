package se.poochoo.fetchchain;

import se.locutus.departuredata.StopDepartureData;

import com.google.common.base.Function;

public abstract class AbstractChainedFunction
    implements Function<Integer, StopDepartureData> {
  Function<Integer, StopDepartureData> inner;

  public AbstractChainedFunction chain(
      Function<Integer, StopDepartureData> inner) {
    this.inner = inner;
    return this;
  }
}
