package se.poochoo;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import se.locutus.Autocomplete;
import se.locutus.departuredata.StopDepartureData;
import se.poochoo.comparators.SmartListDataComparator;
import se.poochoo.proto.Messages.DataSelector;
import se.poochoo.proto.Messages.SmartListData;
import se.poochoo.proto.Messages.SmartRequest;

import com.google.inject.Inject;

public class DepartureSelector {

  @Inject
  private Autocomplete autocomplete;
  @Inject
  private Adapter adapter;

  @Inject
  public DepartureSelector() { };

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

  public List<SmartListData.Builder> selectFromDepartures(
      Map<Integer, StopDepartureData> allDepartures,
      SmartRequest request, boolean debugScore) {
    List<SmartListData.Builder> list = new ArrayList<SmartListData.Builder>();

    // Populate the final list.
    for (Map.Entry<Integer, StopDepartureData> departureEntry
        : allDepartures.entrySet()) {
      list.addAll(adapter.getAllFrom(departureEntry.getValue()));
    }

    // If there are explicit selectors, remove all unwanted items from the list.
    if (request.getExplicitSelectorCount() > 0) {
      filterByExplicitList(request.getExplicitSelectorList(), list);
    }

    // Sort it.
    Collections.sort(
        list,
        new SmartListDataComparator(
            request, autocomplete, debugScore));
    return list;
  }
}
