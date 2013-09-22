package se.poochoo;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import se.locutus.db.PositionCache;
import se.locutus.db.PositionMapping;
import se.poochoo.comparators.PositionMappingComparator;
import se.poochoo.proto.Messages.Score;
import se.poochoo.proto.Messages.SelectionDeviceData;
import se.poochoo.proto.Messages.SelectionDeviceData.Position;
import se.poochoo.proto.Messages.SelectionUserData;
import se.poochoo.proto.Messages.SelectionUserData.SelectionType;

public class StopSelector {

  // We will never select data from more than this many stops.
  private final int MAX_STOPS = 3; 

  private void findNearbyStops(ArrayList<PositionMapping> stopIds,
      Position position,
      List<SelectionUserData> userData) {
    // TODO: Change this API in PositionCache.
    List<PositionMapping> stops =
        PositionCache.findByCoordinates(position.getLat(), position.getLng(), 0);

    for (PositionMapping mapping : stops) {
      stopIds.add(mapping);
    }
  }

  public List<Long> selectStopsFromQuery(SelectionDeviceData deviceData,
      List<SelectionUserData> userData, Score.Builder score) {
    ArrayList<PositionMapping> stops = new ArrayList<PositionMapping>();
    if (deviceData.hasPosition()) {
      findNearbyStops(stops, deviceData.getPosition(), userData);
    }

    if (userData != null) {
      // Add our user promotions.
      for (SelectionUserData selectionData : userData) {
        Long sid = selectionData.getDataSelector().getSid();
        if (!selectionData.getDataSelector().hasResourceHash()) {
          SelectionType selectionType = selectionData.getSelectionType();
          if (selectionType == SelectionType.BINARY_PROMOTE ||
              selectionType == SelectionType.PROMOTE) {
              stops.add(PositionCache.getAndVerifyMapping(sid));
          }
        }
      }
    }

    Collections.sort(stops, new PositionMappingComparator(userData, deviceData, score));

    List<Long> stopIds = new ArrayList<Long>();
    for (PositionMapping mapping : stops) {
      if (stopIds.size() >= MAX_STOPS) {
        break;
      }
      stopIds.add(mapping.getSid());
    }
    return stopIds;
  }
}
