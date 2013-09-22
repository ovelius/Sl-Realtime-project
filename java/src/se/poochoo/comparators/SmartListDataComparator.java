package se.poochoo.comparators;

import java.util.Comparator;
import java.util.List;

import se.poochoo.ScoreValues;
import se.poochoo.ScoreValues.DynamicScoreType;
import se.poochoo.SelectionTypeMap;
import se.poochoo.proto.Messages.ListItem.TrafficType;
import se.poochoo.proto.Messages.ListItem;
import se.poochoo.proto.Messages.Score;
import se.poochoo.proto.Messages.ScoreItem;
import se.poochoo.proto.Messages.ScoreItem.ScoreType;
import se.poochoo.proto.Messages.SelectionUserData;
import se.poochoo.proto.Messages.SelectionUserData.SelectionType;
import se.poochoo.proto.Messages.SmartListData;

public class SmartListDataComparator implements Comparator<SmartListData.Builder> {

  private SelectionTypeMap selectionTypeMap;
  private Score.Builder scoreProtoType;

  public SmartListDataComparator(List<SelectionUserData> userData,  Score.Builder scoreProtoType) {
    selectionTypeMap = new SelectionTypeMap(userData);
    this.scoreProtoType = scoreProtoType;
  }

  private void addScoreDebug(ScoreType type, int value) {
    if (scoreProtoType != null) {
      scoreProtoType.addScoreByItem(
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
      if (userScore > 0) {
        addScoreDebug(ScoreType.USER_PROMOTION, userScore);
      } else {
        addScoreDebug(ScoreType.USER_DEMOTION, userScore);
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
    addScoreDebug(ScoreType.TRAFFIC_TYPE, trafficTypeScore);
    return trafficTypeScore;
  }

  private int scoreByMinutesLeft(SmartListData.Builder record) {
    int minutesLeftScore = 0;
    ListItem listItem = record.getDisplayItem();
    // Demote the more minutes left.
    if (listItem.hasMinutesLeft()) {
      minutesLeftScore = -listItem.getMinutesLeft() * ScoreValues.getCurrentScoreFor(DynamicScoreType.SCORE_PER_MINUTE);
      addScoreDebug(ScoreType.TIME, minutesLeftScore);
    }
    return minutesLeftScore;
  }

  private int score(SmartListData.Builder record) {
    return 
        scoreByUserSelection(record) +
        scoreByTrafficType(record) +
        scoreByMinutesLeft(record);
  }

  @Override
  public int compare(SmartListData.Builder first, SmartListData.Builder second) {
    return score(second) - score(first);
  }
}
