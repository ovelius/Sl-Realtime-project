package se.poochoo.comparators;

import java.util.ArrayList;
import java.util.Collections;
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

  public SmartListDataComparator(List<SelectionUserData> userData) {
    selectionTypeMap = new SelectionTypeMap(userData);
  }

  private int score(SmartListData.Builder record) {
    Score.Builder score = Score.newBuilder();

    SelectionType type = selectionTypeMap.getSelectionTypeFor(record.getSelector());
    int combinedScore = 0;
    if (type != null) {
      int userScore = 0;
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
        score.addScoreByItem(ScoreItem.newBuilder()
            .setScoreType(ScoreType.USER_PROMOTION)
            .setScore(userScore));
      } else {
        score.addScoreByItem(ScoreItem.newBuilder()
            .setScoreType(ScoreType.USER_DEMOTION).setScore(userScore));
      }
      combinedScore += userScore;
    }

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
    score.addScoreByItem(ScoreItem.newBuilder()
        .setScoreType(ScoreType.TRAFFIC_TYPE)
        .setScore(trafficTypeScore));
    combinedScore += trafficTypeScore;

    ListItem listItem = record.getDisplayItem();
    // Demote the more minutes left.
    if (listItem.hasMinutesLeft()) {
      int minutesLeftScore = -listItem.getMinutesLeft() * ScoreValues.getCurrentScoreFor(DynamicScoreType.SCORE_PER_MINUTE);
      score.addScoreByItem(ScoreItem.newBuilder()
          .setScoreType(ScoreType.TIME)
          .setScore(minutesLeftScore));
      combinedScore += minutesLeftScore;
    }
    score.setScore(combinedScore);
    record.getDisplayItemBuilder().setScore(score);
    return combinedScore;
  }

  @Override
  public int compare(SmartListData.Builder first, SmartListData.Builder second) {
    return score(second) - score(first);
  }

  public static List<SmartListData.Builder> sortAndAssignScore(List<SmartListData> orginal,
      List<SelectionUserData> userData) {
    List<SmartListData.Builder> scored = new ArrayList<SmartListData.Builder>();
    for (SmartListData data : orginal) {
      scored.add(SmartListData.newBuilder(data));
    }
    Collections.sort(scored, new SmartListDataComparator(userData));
    return scored;
  }

}
