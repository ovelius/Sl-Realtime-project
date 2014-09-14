package se.poochoo;

import se.poochoo.proto.Messages.DataSelector;
import se.poochoo.proto.Messages.ListItem.ProximityAssessment;
import se.poochoo.proto.Messages.SelectionDeviceData.Position;
import se.poochoo.proto.Messages.SmartListData;

import com.google.inject.Inject;

public class ProximityCalculator {

  private static final float WALKING_SPEED_MS = 1.6f; // 5.76 km/h
  private static final float RUNNING_SPEED_MS = 3.6f; // 12.96 km/h
  private static final int VERY_CLOSE = 250;
  private final RequestDistanceCache requestDistanceCache;

  @Inject
  public ProximityCalculator(
      RequestDistanceCache requestDistanceCache) {
    this.requestDistanceCache = requestDistanceCache;
  }

  public ProximityAssessment attachProximityDataToItem(SmartListData.Builder item)  {
    if (requestDistanceCache.hasPosition()) {
      int secondsLeft = item.getDisplayItem().getSecondsLeft();
      return attachProximityDataToItemInternal(
          secondsLeft,
          getDistanceFromStop(item.getSelector()),
          item);
    }
    return ProximityAssessment.UNKNOWN;
  }

  private float getDistanceFromStop(DataSelector selector) {
    return requestDistanceCache.getDistanceTo(selector.getSid());
  }

  private float walkingSeconds(float distance) {
    return (distance / WALKING_SPEED_MS);
  }

  private float runningSeconds(float distance) {
    return (distance / RUNNING_SPEED_MS);
  }

  private ProximityAssessment attachProximityDataToItemInternal(
      int secondsLeft, float distance, SmartListData.Builder item) {
    ProximityAssessment proximity = getProximityAssessment(secondsLeft, distance);
    item.getDisplayItemBuilder().setProximityAssessment(proximity);
    return proximity;
  }

  private ProximityAssessment getProximityAssessment(int secondsLeft, float distance) {
    Position position = requestDistanceCache.get();
    float uncertainDistance = distance + position.getAccuracy() / 2;
    // User is so close we do not care.
    if (uncertainDistance < VERY_CLOSE) {
      return ProximityAssessment.RELAXED;
    } else if (position.getAccuracy() > (distance / 2)) {
      // Accuracy is too low, we can't make an assessment.
      return ProximityAssessment.UNKNOWN;
    } else {
      // Create an interval for a reasonable walking time.
      float walkingTimeMin = walkingSeconds(uncertainDistance);
      float walkingTimeMax = walkingTimeMin * 1.4f;
      // Estimate the time it would take to run.
      float runningTimeMax = runningSeconds(uncertainDistance) * 1.05f;
      if (secondsLeft < runningTimeMax) {
        // Consider it impossible, time left is less than our estimated running time.
        return ProximityAssessment.IMPOSSIBLE;
      } else if (secondsLeft < walkingTimeMin) {
        // Time is less than our estimated minimum walking time, user can try and run for it.
        return ProximityAssessment.RUN_FOR_IT;
      } else if (secondsLeft <= walkingTimeMax) {
        // Time is within our walking interval, suggest user start walking.
        return ProximityAssessment.MOVE_YOUR_ASS;
      } else if (secondsLeft > walkingTimeMax) {
        // User could be a real slow walker and still make it, advice to stay put.
        return ProximityAssessment.STAY_PUT;
      }
    }
    return ProximityAssessment.UNKNOWN;
  }
}
