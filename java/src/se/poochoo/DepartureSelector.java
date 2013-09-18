package se.poochoo;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import se.locutus.departuredata.Departure;
import se.locutus.departuredata.Departures;
import se.locutus.departuredata.MetroDeparture;
import se.locutus.departuredata.MetroDepartures;
import se.poochoo.DepartureFetcher.StopDepartures;
import se.poochoo.proto.Messages.DataSelector;
import se.poochoo.proto.Messages.ListItem;
import se.poochoo.proto.Messages.SelectionUserData;
import se.poochoo.proto.Messages.SmartListData;

public class DepartureSelector {

  private DataSelector dataSelectorForMetroDeparture(long sid, int hash) {
    return DataSelector.newBuilder()
        .setSid(sid)
        .setResourceHash(hash)
        .build();
  }

  private SmartListData fromMetroDeparture(long sid, int hash, MetroDeparture departure) {
    return SmartListData.newBuilder()
        .setSelector(dataSelectorForMetroDeparture(sid, hash))
        .setDisplayItem(ListItem.newBuilder()
            .setDepartureName(departure.getDisplayRow1())
            .setDepartureTime(departure.getMinute() + " min"))
        .build();
  }

  private DataSelector dataSelectorForDeparture(long sid, Departure departure) {
    String lineNumberAndDestionation = departure.showText(false);
    return DataSelector.newBuilder()
        .setSid(sid)
        .setResourceHash(lineNumberAndDestionation.hashCode())
        .build();
  }

  private SmartListData fromDeparture(long sid, Departure departure) {
    return SmartListData.newBuilder()
        .setSelector(dataSelectorForDeparture(sid, departure))
        .setDisplayItem(ListItem.newBuilder()
            .setDepartureName(departure.getDestination())
            .setDepartureTime(departure.getDisplayTime()))
        .build();
  }

  private void populateListWith(long sid, StopDepartures stopDepartures, List<SmartListData> list) {
    MetroDepartures metroDepartures = stopDepartures.getMetroDepartures();
    Departures departures = stopDepartures.getDepartures();
    if (metroDepartures != null) {
      ArrayList<Departure> metroDepartureList = metroDepartures.getDepartures();
      for (int i = 0; i < metroDepartureList.size(); i++) {
        // TODO: Fix this nasty cast.
        SmartListData listData = fromMetroDeparture(sid, i, (MetroDeparture)metroDepartureList.get(i));
        list.add(listData);
      }
    }
    if (departures != null) {
      ArrayList<Departure> departureList = departures.getDepartures();
      for (int i = 0; i < departureList.size(); i++) {
        SmartListData listData = fromDeparture(sid, departureList.get(i));
        list.add(listData);
      }
    }
  }

  public List<SmartListData> selectFromDepartures(Map<Long, StopDepartures> allDepartures,
      List<SelectionUserData> userData) {
    List<SmartListData> list = new ArrayList<SmartListData>();
    for (Map.Entry<Long, StopDepartures> departureEntry : allDepartures.entrySet()) {
      populateListWith(departureEntry.getKey(), departureEntry.getValue(), list);
    }
    // TODO: Sort departures according to SelectionUserData before returning it.
    return list;
  }
}
