package se.poochoo;

import se.locutus.db.PositionMapping;
import se.locutus.db.PositionQuery;
import se.poochoo.proto.Messages;
import se.poochoo.proto.Messages.DataSelector;
import se.poochoo.proto.Messages.ListItem.ProximityAssessment;
import se.poochoo.proto.Messages.SelectionDeviceData;
import se.poochoo.proto.Messages.SmartListData;

public class ProximityCalculator {

  private static final float WALKING_SPEED_MS = 1.5f;
  private static final float RUNNING_SPEED_MS = 4.0f;
  private static final int VERY_CLOSE = 200;
  private final SelectionDeviceData.Position position;

  public ProximityCalculator(Messages.SmartRequest request) {
    if (request.hasDeviceData() && request.getDeviceData().hasPosition()) {
      this.position = request.getDeviceData().getPosition();
    } else {
      this.position = null;
    }
  }

  public void attachProximityDataToItem(SmartListData.Builder item)  {
    if (position != null) {
      DataSelector selector = item.getSelector();
      PositionMapping mapping = PositionQuery.getAndVerifyMapping(selector.getSid());
      int secondsLeft = item.getDisplayItem().getSecondsLeft();
      attachProximityDataToItemInternal(
          secondsLeft,
          mapping.getRealDistance(position.getLat(), position.getLng()),
          item);
    }
  }

  private float walkingSeconds(float distance) {
    return (distance / WALKING_SPEED_MS);
  }

  private float runningSeconds(float distance) {
    return (distance / RUNNING_SPEED_MS);
  }

  public void attachProximityDataToItemInternal(
      int secondsLeft, float distance, SmartListData.Builder item) {
    float uncertainDistance = distance + position.getAccuracy() / 2;
    if (uncertainDistance < VERY_CLOSE) {
      item.getDisplayItemBuilder().setProximityAssessment(ProximityAssessment.RELAXED);
    } else if (position.getAccuracy() > (distance / 2)) {
      item.getDisplayItemBuilder().setProximityAssessment(ProximityAssessment.UNKNOWN);
    } else {
      float walkingTimeMin = walkingSeconds(uncertainDistance);
      float walkingTimeMax = walkingTimeMin * 1.1f;
      float runningTimeMax = runningSeconds(uncertainDistance) * 1.1f;
      if (secondsLeft < runningTimeMax) {
        item.getDisplayItemBuilder().setProximityAssessment(ProximityAssessment.IMPOSSIBLE);
      } else if (secondsLeft < walkingTimeMin) {
        item.getDisplayItemBuilder().setProximityAssessment(ProximityAssessment.RUN_FOR_IT);
      } else if (secondsLeft <= walkingTimeMax) {
        item.getDisplayItemBuilder().setProximityAssessment(ProximityAssessment.MOVE_YOUR_ASS);
      } else if (secondsLeft > walkingTimeMax) {
        item.getDisplayItemBuilder().setProximityAssessment(ProximityAssessment.STAY_PUT);
      }
    }
  }
}
