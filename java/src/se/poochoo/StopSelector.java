package se.poochoo;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.eclipse.jdt.annotation.Nullable;

import se.locutus.PositionMappingProvider;
import se.locutus.db.PositionMapping;
import se.locutus.db.PositionQuery;
import se.locutus.util.Debug;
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

import com.google.common.base.Predicate;
import com.google.common.collect.FluentIterable;
import com.google.inject.Inject;
import com.google.inject.Provider;

public class StopSelector {

  @Inject
  private PositionQuery positionQuery;
  @Inject
  private PositionMappingProvider positionMappingProvider;
  @Inject
  private Provider<RequestDistanceCache> requestDistanceCacheProvider;

  private void findNearbyStops(Map<Long, RankedStop> currentStops,
      @Nullable Position position) {
    if (position != null) {
      List<PositionMapping> stops = positionQuery.findByCoordinates(position);
      for (PositionMapping mapping : stops) {
        RankedStop rankedStop = currentStops.containsKey(mapping.getSid())
            ? currentStops.get(mapping.getSid())
            : new RankedStop(mapping);
        rankedStop.addMatch(Matches.NEARBY);
        currentStops.put(mapping.getSid(), rankedStop);
      }
    }
  }

  private void findStopsByQuery(Map<Long, RankedStop> currentStops,
      SearchQuery searchQuery) {
    if (searchQuery != null) {
      int limit = VariableValues.getCurrentScoreFor(Variable.SEARCH_QUERY_STOPS_RETURNED);
      String queryString = searchQuery.getQuery();
      if (queryString.length() > 1) {
        List<PositionMapping> stops = positionQuery.searchStopsByName(queryString, limit);
        for (PositionMapping mapping : stops) {
          RankedStop positionRank = currentStops.containsKey(mapping.getSid())
              ? currentStops.get(mapping.getSid())
              :  new RankedStop(mapping);
          positionRank.addMatch(Matches.NAME_MATCH);
          currentStops.put(mapping.getSid(), positionRank);
        }
        if (Character.isDigit(queryString.charAt(0))) {
          stops = positionQuery.searchStopsForDeparture(queryString, limit);
          for (PositionMapping mapping : stops) {
            RankedStop positionRank = currentStops.containsKey(mapping.getSid())
                ? currentStops.get(mapping.getSid())
                :  new RankedStop(mapping);
            positionRank.addMatch(Matches.DEPARTURE_MATCH);
            currentStops.put(mapping.getSid(), positionRank);
          }
        }
      }
    }
  }

  private Set<RankedStop> selectStops(SmartRequest request, SmartResponse.Builder response) {
    SelectionDeviceData.Position position = requestDistanceCacheProvider.get().get();
    SelectionUserData userData = request.getUserSelection();
    Map<Long, RankedStop> stops = new HashMap<Long, RankedStop>();
    // Select from search query first!
    if (request.hasSearchQuery()) {
      findStopsByQuery(stops, request.getSearchQuery());
    }
    if (position != null) {
      findNearbyStops(stops, position);
    }
 
    if (userData != null) {
      // Add our user promotions.
      for (StopDataSelector stopDataSelector : userData.getPromotionsList()) {
        Long sid = stopDataSelector.getSid();
        RankedStop positionRanking = stops.containsKey(sid) 
            ? stops.get(sid)
            :  new RankedStop(positionMappingProvider.getForSid(sid.intValue()));
        positionRanking.addMatch(Matches.USER_PROMOTION);
        StopPopularity.getInstance().reportPromotedPopularity(sid);
        stops.put(sid, positionRanking);
      }
    }

    return FluentIterable.from(stops.values()).filter(badNamePredicate).toSet();
  }

  private final Predicate<RankedStop> badNamePredicate = new Predicate<RankedStop>() {
    @Override
    public boolean apply(RankedStop input) {
      return !input.getPositionMapping().nameIsAllNumbers();
    }
  };

  private List<RankedStop> selectFromExplicitSelection(List<DataSelector> selectors) {
    ArrayList<RankedStop> stopList = new ArrayList<RankedStop>();
    for (DataSelector selector : selectors) {
      stopList.add(new RankedStop(positionMappingProvider.getForSid((int) selector.getSid())));
      StopPopularity.getInstance().reportPopularity(selector.getSid());
    }
    return stopList;
  }

  public List<RankedStop> selectStopsFromQuery(SmartRequest request, SmartResponse.Builder response) {
    if (request.getExplicitSelectorCount() > 0) {
      return selectFromExplicitSelection(request.getExplicitSelectorList());
    }

    ArrayList<RankedStop> stopList = new ArrayList<RankedStop>();
    stopList.addAll(selectStops(request, response));

    Debug.printFormat(getClass(), "Selected %s stops for sorting", stopList.size());
    Collections.sort(stopList, new PositionMappingComparator(
        requestDistanceCacheProvider.get(),
        request.getSearchQuery(),
        response,
        stopList));

    int maxToSelect = VariableValues.getCurrentScoreFor(Variable.MAX_STOPS_TO_SELECT);
    List<RankedStop> stopIds = new ArrayList<RankedStop>();
    for (RankedStop mapping : stopList) {
      if (stopIds.size() >= maxToSelect) {
        break;
      }
      stopIds.add(mapping);
    }
    Statistics.report(getClass(), "selectedStops", stopIds.size());
    return stopIds;
  }
}
