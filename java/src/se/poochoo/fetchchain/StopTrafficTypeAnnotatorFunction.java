package se.poochoo.fetchchain;

import se.locutus.departuredata.StopDepartureData;

public class StopTrafficTypeAnnotatorFunction extends AbstractChainedFunction {

  @Override
  public StopDepartureData apply(Integer key) {
    StopDepartureData data = inner.apply(key);
    // TODO(ovelius): Implement.
    return data;
  }
}
