package se.poochoo;

import java.util.ArrayList;
import java.util.List;

import se.locutus.db.PositionCache;
import se.locutus.db.PositionMapping;
import se.poochoo.proto.Messages.SelectionDeviceData;
import se.poochoo.proto.Messages.SelectionDeviceData.Position;
import se.poochoo.proto.Messages.SelectionUserData;
import se.poochoo.proto.Messages.SelectionUserData.SelectionType;

public class StopSelector {

  // We will never select data from more than this many stops.
  private final int MAX_STOPS = 3; 

  private void findNearbyStops(ArrayList<Long> stopIds, Position position) {
    // TODO: Change this API in PositionCache.
    List<PositionMapping> stops =
        PositionCache.findByCoordinates(position.getLat(), position.getLng(), 0);

    for (PositionMapping mapping : stops) {
      // TODO: Don't allow more than two stops at the moment.
      if (stopIds.size() >= MAX_STOPS) {
        break;
      }
      stopIds.add(mapping.getSid());
    }
  }

  public List<Long> selectStopsFromQuery(SelectionDeviceData deviceData,
      List<SelectionUserData> userData) {
    ArrayList<Long> stopIds = new ArrayList<Long>();
    if (deviceData.hasPosition()) {
      findNearbyStops(stopIds, deviceData.getPosition());
    }

    // TODO: Use the SelectionUserData to select stops.
    if (stopIds.size() < MAX_STOPS && userData != null) {
      for (SelectionUserData selectionData : userData) {
        if (stopIds.size() >= MAX_STOPS) {
          break;
        }
        Long sid = selectionData.getDataSelector().getSid();
        SelectionType selectionType = selectionData.getSelectionType();
        if (selectionType == SelectionType.BINARY_PROMOTE ||
            selectionType == SelectionType.PROMOTE) {
          stopIds.add(sid);
        }
      }
    }

    return stopIds;
  }
}
