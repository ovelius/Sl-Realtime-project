package se.poochoo;

import se.locutus.db.PositionMapping;
import se.locutus.db.PositionQuery;
import se.poochoo.proto.Messages;
import se.poochoo.proto.Messages.DataSelector;
import se.poochoo.proto.Messages.ListItem.ProximityAssessment;
import se.poochoo.proto.Messages.SelectionDeviceData.Position;
import se.poochoo.proto.Messages.SmartListData;

public class ProximityCalculator {

  private static final float WALKING_SPEED_MS = 1.5f;
  private static final int VERY_CLOSE = 200;
  private final Messages.SelectionDeviceData.Position position;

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
          secondsLeft, mapping.getRealDistance(position.getLat(), position.getLng()), item);
    }
  }

  private int walkingSeconds(float distance) {
    return (int)(distance / WALKING_SPEED_MS);
  }

  public void attachProximityDataToItemInternal(int secondsLeft, float distance, SmartListData.Builder item) {
    int uncertainDistance = (int)(distance) + position.getAccuracy() / 2;
    if (uncertainDistance < VERY_CLOSE) {
      item.getDisplayItemBuilder().setProximityAssessment(ProximityAssessment.RELAXED);
    } else if (false) {
      
    }
  }
}
