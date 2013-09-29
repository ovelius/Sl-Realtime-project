package se.poochoo;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import se.locutus.db.PositionCache;
import se.locutus.db.PositionMapping;
import se.poochoo.PositionMappingRanking.Matches;
import se.poochoo.VariableValues.Variable;
import se.poochoo.comparators.PositionMappingComparator;
import se.poochoo.proto.Messages.SearchQuery;
import se.poochoo.proto.Messages.SelectionDeviceData;
import se.poochoo.proto.Messages.SelectionDeviceData.Position;
import se.poochoo.proto.Messages.SelectionUserData;
import se.poochoo.proto.Messages.SmartRequest;
import se.poochoo.proto.Messages.SmartResponse;
import se.poochoo.proto.Messages.StopDataSelector;

public class StopSelector {

  private void findNearbyStops(Set<PositionMappingRanking> currentStops,
      Position position) {
    // TODO: Change this API in PositionCache.
    List<PositionMapping> stops =
        PositionCache.findByCoordinates(position.getLat(), position.getLng(), 0);

    for (PositionMapping mapping : stops) {
      currentStops.add(new PositionMappingRanking(mapping));
    }
  }

  private void findStopsByQuery(Set<PositionMappingRanking> currentStops,
      SearchQuery searchQuery) {
    if (searchQuery != null) {
      int limit = VariableValues.getCurrentScoreFor(Variable.SEARCH_QUERY_STOPS_RETURNED);
      String queryString = searchQuery.getQuery();
      if (queryString.length() > 1) {
      List<PositionMapping> stops = PositionCache.searchStopsByName(queryString, limit);
      for (PositionMapping mapping : stops) {
        PositionMappingRanking positionRank = new PositionMappingRanking(mapping);
        positionRank.addMatch(Matches.NAME_MATCH);
        currentStops.add(positionRank);
      }
        if (Character.isDigit(queryString.charAt(0))) {
          stops = PositionCache.searchStopsForDeparture(queryString, limit);
          for (PositionMapping mapping : stops) {
            PositionMappingRanking positionRank = new PositionMappingRanking(mapping);
            positionRank.addMatch(Matches.DEPARTURE_MATCH);
            currentStops.add(positionRank);
          }
        }
      }
    }
  }

  private Set<PositionMappingRanking> selectStops(SmartRequest request, SmartResponse.Builder response) {
    SelectionDeviceData deviceData = request.getDeviceData();
    SelectionUserData userData = request.getUserSelection();
    Set<PositionMappingRanking> stops = new HashSet<PositionMappingRanking>();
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
        PositionMappingRanking positionRanking = new PositionMappingRanking(PositionCache.getAndVerifyMapping(sid));
        stops.add(positionRanking);
      }
    }
    return stops;
  }

  public List<PositionMappingRanking> selectStopsFromQuery(SmartRequest request, SmartResponse.Builder response) {
    SelectionDeviceData deviceData = request.getDeviceData();
    SelectionUserData userData = request.getUserSelection();

    ArrayList<PositionMappingRanking> stopList = new ArrayList<PositionMappingRanking>();
    stopList.addAll(selectStops(request, response));

    Collections.sort(stopList, new PositionMappingComparator(
        userData, deviceData, request.getSearchQuery(), response));

    int maxStops = VariableValues.getCurrentScoreFor(Variable.MAX_STOPS_TO_LOAD);
    List<PositionMappingRanking> stopIds = new ArrayList<PositionMappingRanking>();
    for (PositionMappingRanking mapping : stopList) {
      if (stopIds.size() >= maxStops) {
        break;
      }
      stopIds.add(mapping);
    }
    return stopIds;
  }
}
