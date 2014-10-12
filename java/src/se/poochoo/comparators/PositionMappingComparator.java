package se.poochoo.comparators;

import java.util.Comparator;
import java.util.List;

import se.locutus.db.PositionMapping;
import se.locutus.db.TrafficTypes.TrafficType;
import se.poochoo.RankedStop;
import se.poochoo.RankedStop.Matches;
import se.poochoo.RequestDistanceCache;
import se.poochoo.VariableValues;
import se.poochoo.VariableValues.Variable;
import se.poochoo.proto.Messages.Score;
import se.poochoo.proto.Messages.ScoreItem;
import se.poochoo.proto.Messages.ScoreItem.ScoreType;
import se.poochoo.proto.Messages.SearchQuery;
import se.poochoo.proto.Messages.SelectionDeviceData.Position;
import se.poochoo.proto.Messages.SmartResponse;
import se.poochoo.proto.Messages.StopScore;

import com.google.inject.Inject;

public class PositionMappingComparator implements Comparator<RankedStop>{

  private final static int CUTOFF_SCORE = -Integer.MAX_VALUE / 2;
  private final RequestDistanceCache requestDistanceCache;
  private final SearchQuery searchQuery;
  // If set attach debug data to the response.
  private final SmartResponse.Builder response;
  private final int stopsSelectedBecauseTheyAreNearby;

  @Inject
  public PositionMappingComparator(
      RequestDistanceCache requestDistanceCache,
      SearchQuery searchQuery,
      SmartResponse.Builder response,
      List<RankedStop> stops) {
    this.requestDistanceCache = requestDistanceCache;
    this.response = response;
    this.searchQuery = searchQuery;
    int stopsNearby = 0;
    for (RankedStop stop : stops) {
      if (stop.hasMatch(Matches.NEARBY)) {
        stopsNearby++;
      }
    }
    this.stopsSelectedBecauseTheyAreNearby = stopsNearby;
  }

  private int scoreByUserSelection(RankedStop positionRanking) {
    if (positionRanking.hasMatch(Matches.USER_PROMOTION)) {
      return VariableValues.getCurrentScoreFor(Variable.PROMOTE_STOP_SCORE);
    }
    return 0;
  }

  private void addScoreDebug(StopScore.Builder  score, ScoreType type, int value) {
    if (score != null && value != 0) {
      score.addScoreByItem(
          ScoreItem.newBuilder().setScoreType(type).setScore(value));
    }
  }

  private int scoreBySearchQuery(RankedStop positionRanking) {
    int queryScore = 0;
    if (searchQuery != null && searchQuery.hasQuery()) {
      if (positionRanking.hasMatch(Matches.NAME_MATCH)) {
        queryScore += VariableValues.getCurrentScoreFor(Variable.SCORE_SEARCH_QUERY_MATCH);
      } else if (!positionRanking.hasMatches()) {
        queryScore -= VariableValues.getCurrentScoreFor(Variable.SCORE_SEARCH_QUERY_MATCH);
      }
    }
    return queryScore;
  }

  private int scoreByDepartureCount(PositionMapping position) {
    double departureCount = position.getDepartureCount();
    int baseCount = VariableValues.getCurrentScoreFor(Variable.DEPARTURE_COUNT_BASE);
    // If the stop has more departures than base, the score will still not be higher.
    double fraction = departureCount / baseCount;
    return (int) Math.min(
        fraction * VariableValues.getCurrentScoreFor(Variable.SCORE_DEPARTURE_COUNT),
        VariableValues.getCurrentScoreFor(Variable.SCORE_DEPARTURE_COUNT)); 
  }

  private int scoreByTrafficType(PositionMapping position) {
    int trafficTypeScore = 0;
    if (position.hasTrafficType(TrafficType.METRO)) {
      trafficTypeScore += VariableValues.getCurrentScoreFor(Variable.SCORE_METRO);
    }
    if (position.hasTrafficType(TrafficType.TRAIN)) {
      trafficTypeScore += VariableValues.getCurrentScoreFor(Variable.SCORE_TRAIN);
    }
    if (position.hasTrafficType(TrafficType.TRAM)) {
      trafficTypeScore += VariableValues.getCurrentScoreFor(Variable.SCORE_TRAM);
    }
    return trafficTypeScore;
  }

  private static int scoreMultipleForPosition(Position position) {
    if (position.getAccuracy()  >= VariableValues.getCurrentScoreFor(Variable.LOW_ACCURACY_CUTOFF)) {
      return VariableValues.getCurrentScoreFor(Variable.SCORE_PER_KM_LOW_ACCURACY);
    }
    return VariableValues.getCurrentScoreFor(Variable.SCORE_PER_KM_HIGH_ACCURACY);
  }

  public static int scoreByDistance(RequestDistanceCache requestDistanceCache,
      RankedStop positionRanking, boolean cutoffEnabled, Score.Builder scoreBuilder) {
    int locationScore = 0;
    Position userPosition = requestDistanceCache.get();
    if (userPosition != null) {
      PositionMapping mapping = positionRanking.getPositionMapping();
      int distanceInMeters = (int)requestDistanceCache.getDistanceTo(mapping.getSid());
      if (!positionRanking.hasSearchMatches()  && 
          cutoffEnabled &&
          distanceInMeters > VariableValues.getCurrentScoreFor(Variable.STOP_NEAR_CUTOFF_METERS)) {
        return CUTOFF_SCORE;
      } else {
        // Assign negative score according to distance.
        int distanceMultiple = scoreMultipleForPosition(userPosition);
        int distanceScore = (distanceInMeters * distanceMultiple) / 1000;
        locationScore -= distanceScore;
      }
    }
    return locationScore;
  }

  private int score(RankedStop positionRanking) {
    PositionMapping position = positionRanking.getPositionMapping();
    StopScore.Builder stopScoreBuilder =
        response == null ? null : StopScore.newBuilder();

    int userScore = scoreByUserSelection(positionRanking);
    if (userScore > 0) {
      addScoreDebug(stopScoreBuilder, ScoreType.USER_PROMOTION, userScore);
    } else {
      addScoreDebug(stopScoreBuilder, ScoreType.USER_DEMOTION, userScore);
    }

    int trafficTypeScore = scoreByTrafficType(position);
    addScoreDebug(stopScoreBuilder, ScoreType.TRAFFIC_TYPE, trafficTypeScore);

    int searchQueryScore = scoreBySearchQuery(positionRanking);
    addScoreDebug(stopScoreBuilder, ScoreType.SEARCH_QUERY, searchQueryScore);

    int distanceScore = scoreByDistance(requestDistanceCache, positionRanking, searchQueryScore <=0, null);
    addScoreDebug(stopScoreBuilder, ScoreType.DISTANCE, distanceScore);
    if (distanceScore == CUTOFF_SCORE) {
      positionRanking.addMatch(Matches.TOO_FAR_AWAY);
    }

    int departureCountScore = scoreByDepartureCount(position);
    addScoreDebug(stopScoreBuilder, ScoreType.DEPARTURE_COUNT, departureCountScore);

    int totalScore = userScore + trafficTypeScore + distanceScore + searchQueryScore + departureCountScore;

    if (response != null) {
      stopScoreBuilder.setPosition(Position.newBuilder()
          .setLat(position.getLat())
          .setLng(position.getLng()));
      stopScoreBuilder.setSid(position.getSid());
      stopScoreBuilder.setScore(totalScore);
      stopScoreBuilder.setStopName(position.getName());
      response.addStopScore(stopScoreBuilder.build());
    }
    return totalScore;
  }

  @Override
  public int compare(RankedStop first, RankedStop second) {
    return score(second) - score(first);
  }
}
