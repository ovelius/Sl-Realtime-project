package se.poochoo.comparators;

import java.util.Comparator;

import se.locutus.PositionMappingProvider;
import se.locutus.db.PositionMapping;
import se.poochoo.RankedStop;
import se.poochoo.RequestDistanceCache;
import se.poochoo.SelectionTypeMap;
import se.poochoo.VariableValues;
import se.poochoo.VariableValues.Variable;
import se.poochoo.proto.Messages.ListItem;
import se.poochoo.proto.Messages.ListItem.TrafficType;
import se.poochoo.proto.Messages.Score;
import se.poochoo.proto.Messages.ScoreItem;
import se.poochoo.proto.Messages.ScoreItem.ScoreType;
import se.poochoo.proto.Messages.SearchQuery;
import se.poochoo.proto.Messages.SmartListData;
import se.poochoo.proto.Messages.SmartRequest;

import com.google.inject.Inject;

public class SmartListDataComparator implements Comparator<SmartListData.Builder> {

  public static final int MINIUM_SCORE_FOR_INCLUSION = -(Integer.MAX_VALUE / 0xFFFF);
  private final SelectionTypeMap selectionTypeMap;
  private final RequestDistanceCache requestDistanceCache;
  private final SearchQuery searchQuery;
  private boolean keepScore = false;
  private final PositionMappingProvider positionMappingProvider;

  @Inject
  public SmartListDataComparator(
      SmartRequest request,
      RequestDistanceCache requestDistanceCache,
      PositionMappingProvider positionMappingProvider,
      boolean keepScore) {
    selectionTypeMap = new SelectionTypeMap(request.getUserSelection());
    this.requestDistanceCache = requestDistanceCache;
    this.keepScore = keepScore;
    this.searchQuery = request.getSearchQuery();
    this.positionMappingProvider = positionMappingProvider;
  }

  private void addScoreDebug(Score.Builder score, ScoreType type, int value) {
    if (score != null && value != 0) {
      score.addScoreByItem(
          ScoreItem.newBuilder().setScoreType(type).setScore(value));
    }
  }

  private int scoreByUserSelection(SmartListData.Builder record) {
    return selectionTypeMap.getScoreMultiplierFor(record.getSelector());
  }

  private int scoreByTrafficType(SmartListData.Builder record) {
    TrafficType trafficType = record.getDisplayItem().getTrafficType();
    int trafficTypeScore = 0;
    switch (trafficType) {
       case METRO:
         trafficTypeScore = VariableValues.getCurrentScoreFor(Variable.SCORE_METRO);
         break;
       case TRAIN:
         trafficTypeScore = VariableValues.getCurrentScoreFor(Variable.SCORE_TRAIN);
         break;
       case TRAM:
         trafficTypeScore = VariableValues.getCurrentScoreFor(Variable.SCORE_TRAM);
         break;
       default:
         break;
    }

    return trafficTypeScore;
  }

  private int searchQueryScore(SmartListData.Builder record) {
    int searchScore = 0;
    if (searchQuery != null) {
      ListItem item = record.getDisplayItem();
      String queryString = searchQuery.getQuery().toLowerCase();
      if (queryString.length() > 0) {
        String departureName = item.getDepartureName().toLowerCase();
        if (departureName.startsWith(queryString)) {
          searchScore += VariableValues.getCurrentScoreFor(
              Variable.SCORE_SEARCH_QUERY_DEPARTURE_PREFIX_MATCH);
        } else if (departureName.contains(queryString)) {
          searchScore += VariableValues.getCurrentScoreFor(
              Variable.SCORE_SEARCH_QUERY_DEPARTURE_CONTAINS_MATCH);
        }
      }
    }
    return searchScore;
  }

  private int scoreByMinutesLeft(SmartListData.Builder record) {
    int minutesLeftScore = 0;
    ListItem listItem = record.getDisplayItem();
    // Demote the more minutes left.
    if (listItem.hasSecondsLeft()) {
      int minutesLeft = listItem.getSecondsLeft() / 60;
      minutesLeftScore = -minutesLeft * VariableValues.getCurrentScoreFor(Variable.SCORE_PER_MINUTE);
    }
    return minutesLeftScore;
  }

  private int score(SmartListData.Builder record) {
    long sid = record.getSelector().getSid();
    PositionMapping mapping = positionMappingProvider.getForSid((int)sid);

    Score.Builder scoreBuilder = keepScore ? Score.newBuilder() : null;

    int userSelectionScore = scoreByUserSelection(record);
    if (userSelectionScore > 0) {
      addScoreDebug(scoreBuilder, ScoreType.USER_PROMOTION, userSelectionScore);
    } else {
      addScoreDebug(scoreBuilder, ScoreType.USER_DEMOTION, userSelectionScore);
    }

    // If already promoted by the userSelectionScore don't give additional boost.
    int sameDepartureDifferentStopScore = userSelectionScore == 0 ?
        selectionTypeMap.getScoreMultiplierNoSidFor(record.getSelector()) : 0;
    addScoreDebug(
        scoreBuilder,
        ScoreType.USER_PROMOTION_AT_OTHER_STOP,
        sameDepartureDifferentStopScore);

    int trafficTypeScore = scoreByTrafficType(record);
    addScoreDebug(scoreBuilder, ScoreType.TRAFFIC_TYPE, trafficTypeScore);

    int minutesLeftScore = scoreByMinutesLeft(record);
    addScoreDebug(scoreBuilder, ScoreType.TIME, minutesLeftScore);

    int distanceScore = PositionMappingComparator.scoreByDistance(
        requestDistanceCache, new RankedStop(mapping), false, null);
    addScoreDebug(scoreBuilder, ScoreType.DISTANCE, distanceScore);

    int searchQueryScore = searchQueryScore(record);
    addScoreDebug(scoreBuilder, ScoreType.SEARCH_QUERY, searchQueryScore);

    int totalScore =
        sameDepartureDifferentStopScore +
        userSelectionScore +
        trafficTypeScore +
        minutesLeftScore +
        distanceScore +
        searchQueryScore;

    if (scoreBuilder != null) {
      scoreBuilder.setScore(totalScore);
      record.getDisplayItemBuilder().setScore(scoreBuilder);
    }
    if (totalScore < MINIUM_SCORE_FOR_INCLUSION) {
      // Clearing the displayItem invalidates the record.
      record.clearDisplayItem();
    }
    return totalScore;
  }

  @Override
  public int compare(SmartListData.Builder first, SmartListData.Builder second) {
    return score(second) - score(first);
  }
}
