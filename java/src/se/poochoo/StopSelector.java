package se.poochoo;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import se.locutus.db.PositionCache;
import se.locutus.db.PositionMapping;
import se.poochoo.comparators.PositionMappingComparator;
import se.poochoo.proto.Messages.SearchQuery;
import se.poochoo.proto.Messages.SelectionDeviceData;
import se.poochoo.proto.Messages.SelectionDeviceData.Position;
import se.poochoo.proto.Messages.SelectionUserData;
import se.poochoo.proto.Messages.SelectionUserData.SelectionType;
import se.poochoo.proto.Messages.SmartRequest;
import se.poochoo.proto.Messages.SmartResponse;

public class StopSelector {

  // We will never select data from more than this many stops.
  private final int MAX_STOPS = 3; 

  private void findNearbyStops(ArrayList<PositionMapping> currentStops,
      Position position,
      List<SelectionUserData> userData) {
    // TODO: Change this API in PositionCache.
    List<PositionMapping> stops =
        PositionCache.findByCoordinates(position.getLat(), position.getLng(), 0);

    currentStops.addAll(stops);
  }

  private void findStopsByQuery(ArrayList<PositionMapping> currentStops,
      SearchQuery searchQuery) {
    if (searchQuery != null) {
      String queryString = searchQuery.getQuery();
      if (queryString.length() > 1) {
      List<PositionMapping> stops = PositionCache.searchStopsByName(queryString, 5);
      currentStops.addAll(stops);
        if (Character.isDigit(queryString.charAt(0))) {
          stops = PositionCache.searchStopsForDeparture(queryString, 5);
          currentStops.addAll(stops);
        }
      }
    }
  }

  public List<Long> selectStopsFromQuery(SmartRequest request, SmartResponse.Builder response) {
    SelectionDeviceData deviceData = request.getDeviceData();
    List<SelectionUserData> userData = request.getUserSelectionList();

    ArrayList<PositionMapping> stops = new ArrayList<PositionMapping>();
    if (deviceData.hasPosition()) {
      findNearbyStops(stops, deviceData.getPosition(), userData);
    }

    if (request.hasSearchQuery()) {
      findStopsByQuery(stops, request.getSearchQuery());
    }

    if (userData != null) {
      // Add our user promotions.
      for (SelectionUserData selectionData : userData) {
        Long sid = selectionData.getDataSelector().getSid();
        SelectionType selectionType = selectionData.getSelectionType();
        if (selectionType == SelectionType.BINARY_PROMOTE ||
            selectionType == SelectionType.PROMOTE) {
            stops.add(PositionCache.getAndVerifyMapping(sid));
        }
      }
    }

    Collections.sort(stops, new PositionMappingComparator(
        userData, deviceData, request.getSearchQuery(), response));

    List<Long> stopIds = new ArrayList<Long>();
    for (PositionMapping mapping : stops) {
      if (stopIds.size() >= MAX_STOPS) {
        break;
      }
      stopIds.add(mapping.getSid());
    }
    return stopIds;
  }
}
