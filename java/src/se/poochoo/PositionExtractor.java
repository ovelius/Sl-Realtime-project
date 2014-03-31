package se.poochoo;

import se.locutus.util.Clock;
import se.poochoo.proto.Messages;
import se.poochoo.proto.Messages.SelectionDeviceData;

public class PositionExtractor {

  private static final int MIN_ACCURACY_REQUIRED = 100;
  private static final long TIME_CUTOFF = 5 * 60 * 1000;

  private static boolean hasReasonableAccuracy(SelectionDeviceData.Position position) {
    return  position.getAccuracy() <= MIN_ACCURACY_REQUIRED;
  }

  private static SelectionDeviceData.Position extrapolate(
      SelectionDeviceData.Position first, SelectionDeviceData.Position second, long age) {
    double deltaT = first.getTime() - second.getTime();
    double latPerMs = (first.getLat() - second.getLat()) / deltaT;
    double lngPerMs = (first.getLng() - second.getLng()) / deltaT;
    return SelectionDeviceData.Position.newBuilder()
        .setAccuracy(first.getAccuracy())
        .setLat(first.getLat() + (latPerMs * age))
        .setLng(first.getLng() + (lngPerMs * age))
        .setTime(-1)
        .build();
  }

  public static SelectionDeviceData.Position fromRequest(Messages.SmartRequest request) {
    if (!request.getDeviceData().hasPosition()) {
      return null;
    }
    SelectionDeviceData.Position first = request.getDeviceData().getPosition();
    if (request.getDeviceData().getPreviousPositionCount() > 0) {
      SelectionDeviceData.Position second = request.getDeviceData().getPreviousPosition(0);
      // The first position must be newer.
      if (first.getTime() > second.getTime()) {
        long timeSince = Clock.currentTimeMillis() - first.getTime();
        if (timeSince < TIME_CUTOFF && timeSince > 0) {
          if (hasReasonableAccuracy(first) && hasReasonableAccuracy(second)) {
            return extrapolate(first, second, timeSince);
          }
        }
      }
    }
    return first;
  }
}
