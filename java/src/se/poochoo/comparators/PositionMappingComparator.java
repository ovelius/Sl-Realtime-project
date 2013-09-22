package se.poochoo.comparators;

import java.util.Comparator;
import java.util.List;

import se.locutus.db.PositionMapping;
import se.locutus.db.TrafficTypes.TrafficType;
import se.poochoo.ScoreValues;
import se.poochoo.ScoreValues.DynamicScoreType;
import se.poochoo.SelectionTypeMap;
import se.poochoo.proto.Messages.SelectionDeviceData;
import se.poochoo.proto.Messages.SelectionDeviceData.Position;
import se.poochoo.proto.Messages.SelectionUserData;
import se.poochoo.proto.Messages.SelectionUserData.SelectionType;

public class PositionMappingComparator implements Comparator<PositionMapping>{

  private final SelectionTypeMap selectionTypeMap;
  private final SelectionDeviceData deviceData;

  public PositionMappingComparator(List<SelectionUserData> userData,
      SelectionDeviceData deviceData) {
    selectionTypeMap = new SelectionTypeMap(userData);
    this.deviceData = deviceData;
  }

  private int score(PositionMapping position) {
    SelectionType type = selectionTypeMap.getSelectionTypeFor(position);
    int combinedScore = 0;
    if (type != null) {
      switch (type) {
        case BINARY_PROMOTE:
          combinedScore += Integer.MAX_VALUE / 2;
          break;
        case PROMOTE:
          combinedScore += ScoreValues.getCurrentScoreFor(DynamicScoreType.PROMOTE_SCORE);
          break;
        case SUPPRESS:
          combinedScore += ScoreValues.getCurrentScoreFor(DynamicScoreType.DEMOTE_SCORE);
          break;
        case BINARY_SUPPRESS:
          combinedScore -= Integer.MAX_VALUE / 2;
          break;
        default:
          break;
      }
    }
    if (position.hasTrafficType(TrafficType.METRO)) {
      combinedScore += ScoreValues.getCurrentScoreFor(DynamicScoreType.SCORE_METRO);
    }
    if (position.hasTrafficType(TrafficType.TRAIN)) {
      combinedScore += ScoreValues.getCurrentScoreFor(DynamicScoreType.SCORE_TRAIN);
    }
    if (position.hasTrafficType(TrafficType.TRAM)) {
      combinedScore += ScoreValues.getCurrentScoreFor(DynamicScoreType.SCORE_TRAM);
    }

    if (deviceData.hasPosition()) {
      Position userPosition = deviceData.getPosition();
      int distanceInMeters = (int) position.getRealDistance(userPosition.getLat(), userPosition.getLng());
      if (distanceInMeters > ScoreValues.getCurrentScoreFor(DynamicScoreType.STOP_NEAR_CUTOFF_METERS)) {
        combinedScore -= Integer.MIN_VALUE / 2 ;
      } else {
        // Assign negative score according to distance.
        int distanceScore = (distanceInMeters * ScoreValues.getCurrentScoreFor(DynamicScoreType.SCORE_PER_KM)) / 1000;
        combinedScore -= distanceScore;
      }
    }
    return combinedScore;
  }

  @Override
  public int compare(PositionMapping first, PositionMapping second) {
    return score(second) - score(first);
  }

}
