package se.poochoo.comparators;

import java.util.Comparator;

import se.locutus.db.PositionMapping;
import se.locutus.db.TrafficTypes.TrafficType;
import se.poochoo.PositionMappingRanking;
import se.poochoo.ScoreValues;
import se.poochoo.ScoreValues.DynamicScoreType;
import se.poochoo.SelectionTypeMap;
import se.poochoo.proto.Messages.Score;
import se.poochoo.proto.Messages.ScoreItem;
import se.poochoo.proto.Messages.SearchQuery;
import se.poochoo.proto.Messages.StopScore;
import se.poochoo.proto.Messages.ScoreItem.ScoreType;
import se.poochoo.proto.Messages.SelectionDeviceData;
import se.poochoo.proto.Messages.SelectionDeviceData.Position;
import se.poochoo.proto.Messages.SelectionUserData;
import se.poochoo.proto.Messages.SmartResponse;

public class PositionMappingComparator implements Comparator<PositionMappingRanking>{

  private final SelectionTypeMap selectionTypeMap;
  private final SelectionDeviceData deviceData;
  private final SearchQuery searchQuery;
  // If set attach debug data to the response.
  private final SmartResponse.Builder response;

  public PositionMappingComparator(
      SelectionUserData userData,
      SelectionDeviceData deviceData,
      SearchQuery searchQuery,
      SmartResponse.Builder response) {
    selectionTypeMap = new SelectionTypeMap(userData);
    this.deviceData = deviceData;
    this.response = response;
    this.searchQuery = searchQuery;
  }

  private int scoreByUserSelection(PositionMapping position) {
    int userScore = selectionTypeMap.getScoreMultiplierFor(position);
    return userScore;
  }

  private void addScoreDebug(StopScore.Builder  score, ScoreType type, int value) {
    if (score != null && value != 0) {
      score.addScoreByItem(
          ScoreItem.newBuilder().setScoreType(type).setScore(value));
    }
  }

  private int scoreBySearchQuery(PositionMapping position) {
    int queryScore = 0;
    if (searchQuery != null && searchQuery.hasQuery()) {
      String queryString = searchQuery.getQuery().toLowerCase();
      String nameLowerCase = position.getName().toLowerCase();
      if (queryString.length() > 1 && nameLowerCase.startsWith(queryString)) {
        queryScore += ScoreValues.getCurrentScoreFor(DynamicScoreType.SCORE_SEARCH_QUERY_MATCH);
      } else {
        queryScore -= ScoreValues.getCurrentScoreFor(DynamicScoreType.SCORE_SEARCH_QUERY_MATCH);
      }
    }
    return queryScore;
  }

  private int scoreByTrafficType(PositionMapping position) {
    int trafficTypeScore = 0;
    if (position.hasTrafficType(TrafficType.METRO)) {
      trafficTypeScore += ScoreValues.getCurrentScoreFor(DynamicScoreType.SCORE_METRO);
    }
    if (position.hasTrafficType(TrafficType.TRAIN)) {
      trafficTypeScore += ScoreValues.getCurrentScoreFor(DynamicScoreType.SCORE_TRAIN);
    }
    if (position.hasTrafficType(TrafficType.TRAM)) {
      trafficTypeScore += ScoreValues.getCurrentScoreFor(DynamicScoreType.SCORE_TRAM);
    }
    return trafficTypeScore;
  }

  public static int scoreByDistance(SelectionDeviceData deviceData, PositionMapping position, Score.Builder scoreBuilder) {
    int locationScore = 0;
    if (deviceData.hasPosition()) {
      // TODO: Decrease with accuracy.
      Position userPosition = deviceData.getPosition();
      int distanceInMeters = (int) position.getRealDistance(userPosition.getLat(), userPosition.getLng());
      if (distanceInMeters > ScoreValues.getCurrentScoreFor(DynamicScoreType.STOP_NEAR_CUTOFF_METERS)) {
        locationScore -= Integer.MIN_VALUE / 2 ;
      } else {
        // Assign negative score according to distance.
        int distanceScore = (distanceInMeters * ScoreValues.getCurrentScoreFor(DynamicScoreType.SCORE_PER_KM)) / 1000;
        locationScore -= distanceScore;
      }
    }
    return locationScore;
  }

  private int score(PositionMappingRanking positionRanking) {
	  PositionMapping position = positionRanking.getPositionMapping();
    // Special case
    if (position.nameIsAllNumbers()) {
      return -(Integer.MAX_VALUE / 2); 
    }

    StopScore.Builder stopScoreBuilder =
        response == null ? null : StopScore.newBuilder();

    int userScore = scoreByUserSelection(position);
    if (userScore > 0) {
      addScoreDebug(stopScoreBuilder, ScoreType.USER_PROMOTION, userScore);
    } else {
      addScoreDebug(stopScoreBuilder, ScoreType.USER_DEMOTION, userScore);
    }

    int trafficTypeScore = scoreByTrafficType(position);
    addScoreDebug(stopScoreBuilder, ScoreType.TRAFFIC_TYPE, trafficTypeScore);

    int distanceScore = scoreByDistance(deviceData, position, null);
    addScoreDebug(stopScoreBuilder, ScoreType.DISTANCE, distanceScore);

    int searchQueryScore = scoreBySearchQuery(position);
    addScoreDebug(stopScoreBuilder, ScoreType.SEARCH_QUERY, searchQueryScore);

    int totalScore = userScore + trafficTypeScore + distanceScore + searchQueryScore;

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
  public int compare(PositionMappingRanking first, PositionMappingRanking second) {
    return score(second) - score(first);
  }

}
