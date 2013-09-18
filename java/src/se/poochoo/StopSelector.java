package se.poochoo;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import se.locutus.db.PositionCache;
import se.locutus.db.PositionMapping;
import se.poochoo.proto.Messages.SelectionDeviceData;
import se.poochoo.proto.Messages.SelectionDeviceData.Position;
import se.poochoo.proto.Messages.SelectionUserData;

public class StopSelector {

  private List<Long> findNearbyStops(Position position) {
    // TODO: Change this API in PositionCache.
    List<PositionMapping> stops =
        PositionCache.findByCoordinates(position.getLat(), position.getLng(), 0);

    ArrayList<Long> stopIds = new ArrayList<Long>();
    for (PositionMapping mapping : stops) {
      // TODO: Don't allow more than two stops at the moment.
      if (stopIds.size() > 2) {
        break;
      }
      stopIds.add(mapping.getSid());
    }
    return stopIds;
  }

  public List<Long> selectStopsFromQuery(SelectionDeviceData deviceData,
      List<SelectionUserData> userData) {
    if (deviceData.hasPosition()) {
      return findNearbyStops(deviceData.getPosition());
    }
    // TODO: Use the SelectionUserData to select stops.
    return Collections.emptyList();
  }
}
