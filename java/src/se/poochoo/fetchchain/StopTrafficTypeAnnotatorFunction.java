package se.poochoo.fetchchain;

import java.time.Clock;
import java.time.Duration;
import java.util.Collection;

import se.locutus.PositionMappingProvider;
import se.locutus.db.PositionMapping;
import se.locutus.departuredata.ApiHacks;
import se.locutus.departuredata.DepartureData;
import se.locutus.departuredata.MetroDepartureData;
import se.locutus.departuredata.StopDepartureData;
import se.locutus.util.Debug;
import se.locutus.util.DepartureStatistics;
import se.poochoo.Statistics;
import se.poochoo.VariableValues;
import se.poochoo.VariableValues.Variable;
import se.poochoo.function.Functions;

import com.google.common.collect.ImmutableList;
import com.google.inject.Inject;

/**
 * Ensures that each stop is properly annoated with the TrafficType:s that
 * departures from that stop.
 * 
 * Also makes sure departures are in the departure list for a stop.
 */
public class StopTrafficTypeAnnotatorFunction
    extends AbstractChainedFunction<Integer, StopDepartureData> {

  private static final Duration UPDATE_DEPARTURES_INTERVAL = Duration.ofHours(1);

  @Inject
  private Clock clock;
  @Inject
  private PositionMappingProvider positionMappingProvider;
  @Inject
  private DepartureStatistics departureStatistics;

  @Override
  public StopDepartureData apply(Integer key) {
    StopDepartureData data = inner.apply(key);
    PositionMapping mapping = positionMappingProvider.getForSid(key);
    ImmutableList<MetroDepartureData> departureDatas = data.getAllData();
    maybeUpdateStopDepartures(mapping, departureDatas);
    for (MetroDepartureData departureData : departureDatas) {
      if (!mapping.hasTrafficType(departureData.getTrafficType())) {
        Statistics.report(getClass(), "UpdateStopTrafficType");
        Debug.printFormat(
            getClass(), "Updating %s with TrafficType %s",
            mapping.getSid(), departureData.getTrafficType());
        mapping.setTrafficTypeWriteThrough(departureData.getTrafficType());
      }
    }
    for (DepartureData departureData : data.getDepartureData()) {
      departureStatistics.registerDepartureDeviation(departureData);
    }
    return data;
  }

  private void maybeUpdateStopDepartures(
      PositionMapping mapping,
      Collection<MetroDepartureData> departureData) {
    int departureCount = mapping.getDepartureCount();
    if (departureCount < departureData.size()) {
      updateStopDepartures(mapping, departureData);
    } else if (clock.instant().minus(UPDATE_DEPARTURES_INTERVAL)
        .isAfter(mapping.getLastDepartureStoreTime()) ||
        VariableValues.getEnabledState(Variable.UPDATE_DEPARTURES_ON_EACH_LOAD)) {
      Statistics.report(getClass(), "time_to_update_departures");
      updateStopDepartures(mapping, departureData);
    }
  }

  private void updateStopDepartures(
      PositionMapping mapping,
      Collection<MetroDepartureData> departureData) {
    ImmutableList.Builder<String> departures = ImmutableList.builder();
    for (MetroDepartureData data : departureData) {
      String name = Functions.DEPARTURE_NAME.apply(data);
      if (ApiHacks.isBlackListedDeparture(name)) {
        // Hack.
        continue;
      }
      departures.add(new StringBuilder("'")
          .append(name)
          .append("'").toString());
    }
    mapping.storeDepartures(departures.build(), clock.instant());
  }
}
