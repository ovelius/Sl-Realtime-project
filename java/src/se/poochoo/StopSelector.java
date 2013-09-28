package se.poochoo;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import se.locutus.db.PositionCache;
import se.locutus.db.PositionMapping;
import se.poochoo.ScoreValues.DynamicScoreType;
import se.poochoo.comparators.PositionMappingComparator;
import se.poochoo.proto.Messages.SearchQuery;
import se.poochoo.proto.Messages.SelectionDeviceData;
import se.poochoo.proto.Messages.SelectionDeviceData.Position;
import se.poochoo.proto.Messages.SelectionUserData;
import se.poochoo.proto.Messages.SmartRequest;
import se.poochoo.proto.Messages.SmartResponse;
import se.poochoo.proto.Messages.StopDataSelector;

public class StopSelector {

  private void findNearbyStops(Set<PositionMapping> currentStops,
      Position position) {
    // TODO: Change this API in PositionCache.
    List<PositionMapping> stops =
        PositionCache.findByCoordinates(position.getLat(), position.getLng(), 0);

    currentStops.addAll(stops);
  }

  private void findStopsByQuery(Set<PositionMapping> currentStops,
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

  private Set<PositionMapping> selectStops(SmartRequest request, SmartResponse.Builder response) {
    SelectionDeviceData deviceData = request.getDeviceData();
    SelectionUserData userData = request.getUserSelection();
    Set<PositionMapping> stops = new HashSet<PositionMapping>();
    if (deviceData.hasPosition()) {
      findNearbyStops(stops, deviceData.getPosition());
    }

    if (request.hasSearchQuery()) {
      findStopsByQuery(stops, request.getSearchQuery());
    }

    if (userData != null) {
      // Add our user promotions.
      for (StopDataSelector stopDataSelector : userData.getPromotionsList()) {
        Long sid = stopDataSelector.getSid();
        stops.add(PositionCache.getAndVerifyMapping(sid));
      }
    }
    return stops;
  }

  public List<Long> selectStopsFromQuery(SmartRequest request, SmartResponse.Builder response) {
    SelectionDeviceData deviceData = request.getDeviceData();
    SelectionUserData userData = request.getUserSelection();

    ArrayList<PositionMapping> stopList = new ArrayList<PositionMapping>();
    stopList.addAll(selectStops(request, response));

    Collections.sort(stopList, new PositionMappingComparator(
        userData, deviceData, request.getSearchQuery(), response));

    int maxStops = ScoreValues.getCurrentScoreFor(DynamicScoreType.MAX_STOPS_TO_LOAD);
    List<Long> stopIds = new ArrayList<Long>();
    for (PositionMapping mapping : stopList) {
      if (stopIds.size() >= maxStops) {
        break;
      }
      stopIds.add(mapping.getSid());
    }
    return stopIds;
  }
}
