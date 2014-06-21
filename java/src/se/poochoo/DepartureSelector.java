package se.poochoo;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.google.common.collect.Sets;
import com.google.inject.Inject;

import se.locutus.db.PositionMapping;
import se.locutus.db.PositionQuery;
import se.locutus.departuredata.Departure;
import se.locutus.departuredata.Departures;
import se.locutus.departuredata.MetroDeparture;
import se.locutus.departuredata.MetroDepartures;
import se.poochoo.DepartureFetcher.StopDepartures;
import se.poochoo.VariableValues.Variable;
import se.poochoo.comparators.SmartListDataComparator;
import se.poochoo.proto.Messages.DataSelector;
import se.poochoo.proto.Messages.SelectionDeviceData;
import se.poochoo.proto.Messages.SelectionUserData;
import se.poochoo.proto.Messages.SmartListData;
import se.poochoo.proto.Messages.SmartRequest;

public class DepartureSelector {

  @Inject
  public DepartureSelector() { };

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
        List<SmartListData.Builder> metroList = Adapters.listDataListFromMetroDeparture(
            sid, metroDepartures.getStopAreaName(), (MetroDeparture)metroDepartureList.get(i),
            metroDepartures.getCreateTime());

        if (VariableValues.getEnabledState(Variable.UPDATE_METRODEPARTURES_ON_EACH_LOAD)) {
          Set<String> metroSet = Sets.newHashSet();
          PositionMapping mapping = PositionQuery.getAndVerifyMapping(sid);
          for (SmartListData.Builder metroItem : metroList) {
            metroSet.add("'" + metroItem.getDisplayItem().getDepartureName() + "'");
          }
          Statistics.report("updateMetroDepartures");
          mapping.storeDepartures(metroSet, true);
        }

        list.addAll(metroList);
      }
    }
    if (departures != null) {
      ArrayList<Departure> departureList = departures.getDepartures();
      for (int i = 0; i < departureList.size(); i++) {
        SmartListData.Builder listData = Adapters.fromDeparture(
            sid, departures.getStopAreaName(), departures.getCreateTime(), departureList.get(i));
        if (listData != null) {
          Adapters.addAfterChecks(list, listData);
        }
      }
    }
  }

  private void filterByExplicitList(List<DataSelector> selectors, List<SmartListData.Builder> list) {
    // Filter away stuff we don't want.
    for (int i = list.size() - 1; i >= 0; i--) {
      SmartListData.Builder listItem = list.get(i);
      for (DataSelector selector : selectors) {
        if (!listItem.getSelector().equals(selector)) {
          list.remove(i);
        }
      }
    }
  }

  public List<SmartListData.Builder> selectFromDepartures(Map<Long, StopDepartures> allDepartures,
      SmartRequest request, boolean debugScore) {
    SelectionUserData userData = request.getUserSelection();
    SelectionDeviceData deviceData = request.getDeviceData();

    List<SmartListData.Builder> list = new ArrayList<SmartListData.Builder>();

    // Populate the final list.
    for (Map.Entry<Long, StopDepartures> departureEntry : allDepartures.entrySet()) {
      populateListWith(departureEntry.getKey(), departureEntry.getValue(), list);
    }

    // If there are explicit selectors, remove all unwanted items from the list.
    if (request.getExplicitSelectorCount() > 0) {
      filterByExplicitList(request.getExplicitSelectorList(), list);
    }

    // Sort it.
    Collections.sort(list, new SmartListDataComparator(
        userData, deviceData, request.getSearchQuery(), debugScore));
    return list;
  }
}
