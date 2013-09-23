package se.poochoo.comparators;

import java.util.Comparator;
import java.util.List;

import se.locutus.db.PositionCache;
import se.locutus.db.PositionMapping;
import se.poochoo.ScoreValues;
import se.poochoo.ScoreValues.DynamicScoreType;
import se.poochoo.SelectionTypeMap;
import se.poochoo.proto.Messages.ListItem.TrafficType;
import se.poochoo.proto.Messages.ListItem;
import se.poochoo.proto.Messages.Score;
import se.poochoo.proto.Messages.ScoreItem;
import se.poochoo.proto.Messages.SelectionDeviceData;
import se.poochoo.proto.Messages.ScoreItem.ScoreType;
import se.poochoo.proto.Messages.SelectionUserData;
import se.poochoo.proto.Messages.SelectionUserData.SelectionType;
import se.poochoo.proto.Messages.SmartListData;

public class SmartListDataComparator implements Comparator<SmartListData.Builder> {

  private SelectionTypeMap selectionTypeMap;
  private final SelectionDeviceData deviceData;
  private boolean keepScore = false;

  public SmartListDataComparator(
      List<SelectionUserData> userData,
      SelectionDeviceData deviceData,
      boolean keepScore) {
    selectionTypeMap = new SelectionTypeMap(userData);
    this.deviceData = deviceData;
    this.keepScore = keepScore;
  }

  private void addScoreDebug(Score.Builder score, ScoreType type, int value) {
    if (score != null && value != 0) {
      score.addScoreByItem(
          ScoreItem.newBuilder().setScoreType(type).setScore(value));
    }
  }

  private int scoreByUserSelection(SmartListData.Builder record) {
    SelectionType type = selectionTypeMap.getSelectionTypeFor(record.getSelector());
    int userScore = 0;
    if (type != null) {
      switch (type) {
        case BINARY_PROMOTE:
          userScore = Integer.MAX_VALUE / 2;
          break;
        case PROMOTE:
          userScore = ScoreValues.getCurrentScoreFor(DynamicScoreType.PROMOTE_SCORE);
          break;
        case SUPPRESS:
          userScore = ScoreValues.getCurrentScoreFor(DynamicScoreType.DEMOTE_SCORE);
          break;
        case BINARY_SUPPRESS:
          userScore = Integer.MAX_VALUE / 2;
          break;
      }
    }
    return userScore;
  }

  private int scoreByTrafficType(SmartListData.Builder record) {
    TrafficType trafficType = record.getDisplayItem().getTrafficType();
    int trafficTypeScore = 0;
    switch (trafficType) {
       case METRO:
         trafficTypeScore = ScoreValues.getCurrentScoreFor(DynamicScoreType.SCORE_METRO);
         break;
       case TRAIN:
         trafficTypeScore = ScoreValues.getCurrentScoreFor(DynamicScoreType.SCORE_TRAIN);
         break;
       case TRAM:
         trafficTypeScore = ScoreValues.getCurrentScoreFor(DynamicScoreType.SCORE_TRAM);
         break;
       default:
         break;
    }

    return trafficTypeScore;
  }

  private int scoreByMinutesLeft(SmartListData.Builder record) {
    int minutesLeftScore = 0;
    ListItem listItem = record.getDisplayItem();
    // Demote the more minutes left.
    if (listItem.hasMinutesLeft()) {
      minutesLeftScore = -listItem.getMinutesLeft() * ScoreValues.getCurrentScoreFor(DynamicScoreType.SCORE_PER_MINUTE);
    }
    return minutesLeftScore;
  }

  private int score(SmartListData.Builder record) {
    long sid = record.getSelector().getSid();
    PositionMapping mapping = PositionCache.getAndVerifyMapping(sid);

    Score.Builder scoreBuilder = keepScore ? Score.newBuilder() : null;

    int userSelectionScore = scoreByUserSelection(record);
    if (userSelectionScore > 0) {
      addScoreDebug(scoreBuilder, ScoreType.USER_PROMOTION, userSelectionScore);
    } else {
      addScoreDebug(scoreBuilder, ScoreType.USER_DEMOTION, userSelectionScore);
    }

    int trafficTypeScore = scoreByTrafficType(record);
    addScoreDebug(scoreBuilder, ScoreType.TRAFFIC_TYPE, trafficTypeScore);

    int minutesLeftScore = scoreByMinutesLeft(record);
    addScoreDebug(scoreBuilder, ScoreType.TIME, minutesLeftScore);

    int distanceScore = PositionMappingComparator.scoreByDistance(
        deviceData, mapping, scoreBuilder);

    int totalScore = userSelectionScore + trafficTypeScore +  minutesLeftScore + distanceScore;
    if (scoreBuilder != null) {
      scoreBuilder.setScore(totalScore);
      record.getDisplayItemBuilder().setScore(scoreBuilder);
    }
    return totalScore;
  }

  @Override
  public int compare(SmartListData.Builder first, SmartListData.Builder second) {
    return score(second) - score(first);
  }
}
