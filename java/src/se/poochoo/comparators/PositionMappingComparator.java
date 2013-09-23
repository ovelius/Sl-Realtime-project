package se.poochoo.comparators;

import java.util.Comparator;
import java.util.List;

import se.locutus.db.PositionMapping;
import se.locutus.db.TrafficTypes.TrafficType;
import se.poochoo.ScoreValues;
import se.poochoo.ScoreValues.DynamicScoreType;
import se.poochoo.SelectionTypeMap;
import se.poochoo.proto.Messages.Score;
import se.poochoo.proto.Messages.ScoreItem;
import se.poochoo.proto.Messages.ScoreItem.ScoreType;
import se.poochoo.proto.Messages.SelectionDeviceData;
import se.poochoo.proto.Messages.SelectionDeviceData.Position;
import se.poochoo.proto.Messages.SelectionUserData;

public class PositionMappingComparator implements Comparator<PositionMapping>{

  private final SelectionTypeMap selectionTypeMap;
  private final SelectionDeviceData deviceData;

  public PositionMappingComparator(List<SelectionUserData> userData,
      SelectionDeviceData deviceData) {
    selectionTypeMap = new SelectionTypeMap(userData);
    this.deviceData = deviceData;
  }

  private int scoreByUserSelection(PositionMapping position) {
    int userScore = selectionTypeMap.getScoreMultiplierFor(position);
    return userScore;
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
        if (scoreBuilder != null) {
          scoreBuilder.addScoreByItem(
              ScoreItem.newBuilder()
              .setScoreType(ScoreType.DISTANCE)
              .setScore(locationScore));
        }
      }
    }
    return locationScore;
  }

  private int score(PositionMapping position) {
    return
        scoreByUserSelection(position) +
        scoreByTrafficType(position) +
        scoreByDistance(deviceData, position, null);
  }

  @Override
  public int compare(PositionMapping first, PositionMapping second) {
    return score(second) - score(first);
  }

}
