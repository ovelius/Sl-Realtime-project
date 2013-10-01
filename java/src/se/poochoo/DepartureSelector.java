package se.poochoo;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import se.locutus.departuredata.Departure;
import se.locutus.departuredata.Departures;
import se.locutus.departuredata.MetroDeparture;
import se.locutus.departuredata.MetroDepartures;
import se.poochoo.DepartureFetcher.StopDepartures;
import se.poochoo.comparators.SmartListDataComparator;
import se.poochoo.proto.Messages.SelectionDeviceData;
import se.poochoo.proto.Messages.SelectionUserData;
import se.poochoo.proto.Messages.SmartListData;
import se.poochoo.proto.Messages.SmartRequest;

public class DepartureSelector {

  private void populateListWith(
      long sid,
      StopDepartures stopDepartures,
      List<SmartListData.Builder> list) {
    MetroDepartures metroDepartures = stopDepartures.getMetroDepartures();
    Departures departures = stopDepartures.getDepartures();
    if (metroDepartures != null) {
      ArrayList<Departure> metroDepartureList = metroDepartures.getDepartures();
      for (int i = 0; i < metroDepartureList.size(); i++) {
        // TODO: Fix this nasty cast.
        // TODO: Use listDataListFromMetroDeparture instead for all departures.
        SmartListData.Builder listData = Adapters.fromMetroDeparture(
            sid, metroDepartures.getStopAreaName(),(MetroDeparture)metroDepartureList.get(i),
            metroDepartures.getCreateTime());
        list.add(listData);
      }
    }
    if (departures != null) {
      ArrayList<Departure> departureList = departures.getDepartures();
      for (int i = 0; i < departureList.size(); i++) {
        SmartListData.Builder listData = Adapters.fromDeparture(
            sid, departures.getStopAreaName(), departureList.get(i));
        if (listData != null) {
          list.add(listData);
        }
      }
    }
  }

  public List<SmartListData.Builder> selectFromDepartures(Map<Long, StopDepartures> allDepartures,
      SmartRequest request, boolean debugScore) {
    SelectionUserData userData = request.getUserSelection();
    SelectionDeviceData deviceData = request.getDeviceData();

    // Populate the final list.
    List<SmartListData.Builder> list = new ArrayList<SmartListData.Builder>();
    for (Map.Entry<Long, StopDepartures> departureEntry : allDepartures.entrySet()) {
      populateListWith(departureEntry.getKey(), departureEntry.getValue(), list);
    }

    // Sort it.
    Collections.sort(list, new SmartListDataComparator(
        userData, deviceData, request.getSearchQuery(), debugScore));
    return list;
  }
}
