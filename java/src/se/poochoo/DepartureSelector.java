package se.poochoo;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Future;

import se.locutus.Autocomplete;
import se.locutus.departuredata.StopDepartureData;
import se.poochoo.comparators.SmartListDataComparator;
import se.poochoo.proto.Messages.DataSelector;
import se.poochoo.proto.Messages.SmartListData;
import se.poochoo.proto.Messages.SmartRequest;

import com.google.common.base.Throwables;
import com.google.common.collect.ImmutableSet;
import com.google.inject.Inject;
import com.google.inject.Provider;

public class DepartureSelector {

  @Inject
  private Autocomplete autocomplete;
  @Inject
  private Adapter adapter;
  @Inject
  private Provider<RequestDistanceCache> requestDistanceCacheProvider;

  private void filterByExplicitList(List<DataSelector> selectors, List<SmartListData.Builder> list) {
    // Filter away stuff we don't want.
    ImmutableSet.Builder<DataSelector> requestedSelectorsBuilder = ImmutableSet.builder();
    for (DataSelector inputSelector : selectors) {
      requestedSelectorsBuilder.add(inputSelector.toBuilder().clearMetro().build());
    }
    ImmutableSet<DataSelector> requestedSelectors = requestedSelectorsBuilder.build();
    for (int i = list.size() - 1; i >= 0; i--) {
      SmartListData.Builder listItem = list.get(i);
      DataSelector itemSelector = listItem.getSelector().toBuilder().clearMetro().build();
      if (!requestedSelectors.contains(itemSelector)) {
        list.remove(i);
      }
    }
  }

  public List<SmartListData.Builder> selectFromDepartures(
      Map<Integer, Future<StopDepartureData>> allDepartures,
      SmartRequest request, boolean debugScore) {
    List<SmartListData.Builder> list = new ArrayList<SmartListData.Builder>();

    // Populate the final list.
    for (Map.Entry<Integer, Future<StopDepartureData>> departureEntry
        : allDepartures.entrySet()) {
      try {
        list.addAll(adapter.getAllFrom(departureEntry.getValue().get(), departureEntry.getKey()));
      } catch (Exception e) {
        Throwables.propagate(e);
      }
    }

    // If there are explicit selectors, remove all unwanted items from the list.
    if (request.getExplicitSelectorCount() > 0) {
      filterByExplicitList(request.getExplicitSelectorList(), list);
    }

    // Sort it.
    Collections.sort(
        list,
        new SmartListDataComparator(
            request,
            requestDistanceCacheProvider.get(),
            autocomplete,
            debugScore));
    return list;
  }
}
