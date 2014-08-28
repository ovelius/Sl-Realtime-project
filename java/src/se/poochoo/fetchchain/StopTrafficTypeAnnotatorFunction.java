package se.poochoo.fetchchain;

import se.locutus.db.PositionMapping;
import se.locutus.db.PositionQuery;
import se.locutus.departuredata.MetroDepartureData;
import se.locutus.departuredata.StopDepartureData;
import se.locutus.util.Debug;
import se.poochoo.Statistics;

import com.google.inject.Inject;

public class StopTrafficTypeAnnotatorFunction
    extends AbstractChainedFunction<Integer, StopDepartureData> {

  private final PositionQuery positionQuery;

  @Inject
  public StopTrafficTypeAnnotatorFunction(PositionQuery positionQuery) {
    this.positionQuery = positionQuery;
  }

  @Override
  public StopDepartureData apply(Integer key) {
    StopDepartureData data = inner.apply(key);
    PositionMapping mapping = positionQuery.getAndVerifyMapping(key);
    for (MetroDepartureData departureData : data.getAllData()) {
      if (!mapping.hasTrafficType(departureData.getTrafficType())) {
        Statistics.report(getClass(), "UpdateStopTrafficType");
        Debug.printFormat(
            getClass(), "Updating %s with TrafficType %s",
            mapping.getSid(), departureData.getTrafficType());
        mapping.setTrafficTypeWriteThrough(departureData.getTrafficType());
      }
    }
    return data;
  }
}
