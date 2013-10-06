package se.poochoo;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import se.locutus.db.PositionQuery;
import se.locutus.db.PositionMapping;
import se.poochoo.RankedStop.Matches;
import se.poochoo.VariableValues.Variable;
import se.poochoo.comparators.PositionMappingComparator;
import se.poochoo.proto.Messages.DataSelector;
import se.poochoo.proto.Messages.SearchQuery;
import se.poochoo.proto.Messages.SelectionDeviceData;
import se.poochoo.proto.Messages.SelectionDeviceData.Position;
import se.poochoo.proto.Messages.SelectionUserData;
import se.poochoo.proto.Messages.SmartRequest;
import se.poochoo.proto.Messages.SmartResponse;
import se.poochoo.proto.Messages.StopDataSelector;

public class StopSelector {

  private void findNearbyStops(Set<RankedStop> currentStops,
      Position position) {
    // TODO: Change this API in PositionCache.
    List<PositionMapping> stops =
        PositionQuery.findByCoordinates(position.getLat(), position.getLng(), 0);

    for (PositionMapping mapping : stops) {
      currentStops.add(new RankedStop(mapping));
    }
  }

  private void findStopsByQuery(Set<RankedStop> currentStops,
      SearchQuery searchQuery) {
    if (searchQuery != null) {
      int limit = VariableValues.getCurrentScoreFor(Variable.SEARCH_QUERY_STOPS_RETURNED);
      String queryString = searchQuery.getQuery();
      if (queryString.length() > 1) {
        List<PositionMapping> stops = PositionQuery.searchStopsByName(queryString, limit);
        for (PositionMapping mapping : stops) {
          RankedStop positionRank = new RankedStop(mapping);
          positionRank.addMatch(Matches.NAME_MATCH);
          currentStops.add(positionRank);
        }
        if (Character.isDigit(queryString.charAt(0))) {
          stops = PositionQuery.searchStopsForDeparture(queryString, limit);
          for (PositionMapping mapping : stops) {
            RankedStop positionRank = new RankedStop(mapping);
            positionRank.addMatch(Matches.DEPARTURE_MATCH);
            currentStops.add(positionRank);
          }
        }
      }
    }
  }

  private Set<RankedStop> selectStops(SmartRequest request, SmartResponse.Builder response) {
    SelectionDeviceData deviceData = request.getDeviceData();
    SelectionUserData userData = request.getUserSelection();
    Set<RankedStop> stops = new HashSet<RankedStop>();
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
        RankedStop positionRanking = new RankedStop(PositionQuery.getAndVerifyMapping(sid));
        positionRanking.addMatch(Matches.USER_PROMOTION);
        stops.add(positionRanking);
      }
    }
    return stops;
  }

  private List<RankedStop> selectFromExplicitSelection(List<DataSelector> selectors) {
    ArrayList<RankedStop> stopList = new ArrayList<RankedStop>();
    for (DataSelector selector : selectors) {
      stopList.add(new RankedStop(PositionQuery.getAndVerifyMapping(selector.getSid())));
    }
    return stopList;
  }

  public List<RankedStop> selectStopsFromQuery(SmartRequest request, SmartResponse.Builder response) {
    SelectionDeviceData deviceData = request.getDeviceData();
    SelectionUserData userData = request.getUserSelection();

    if (request.getExplicitSelectorCount() > 0) {
      return selectFromExplicitSelection(request.getExplicitSelectorList());
    }

    ArrayList<RankedStop> stopList = new ArrayList<RankedStop>();
    stopList.addAll(selectStops(request, response));

    Collections.sort(stopList, new PositionMappingComparator(
        userData, deviceData, request.getSearchQuery(), response));

    int maxToSelect = VariableValues.getCurrentScoreFor(Variable.MAX_STOPS_TO_SELECT);
    List<RankedStop> stopIds = new ArrayList<RankedStop>();
    for (RankedStop mapping : stopList) {
      if (stopIds.size() >= maxToSelect) {
        break;
      }
      stopIds.add(mapping);
    }
    return stopIds;
  }
}
