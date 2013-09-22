package se.poochoo;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import se.locutus.db.TrafficTypes;
import se.locutus.departuredata.Departure;
import se.locutus.departuredata.Departures;
import se.locutus.departuredata.MetroDeparture;
import se.locutus.departuredata.MetroDepartures;
import se.poochoo.DepartureFetcher.StopDepartures;
import se.poochoo.comparators.SmartListDataComparator;
import se.poochoo.proto.Messages.DataSelector;
import se.poochoo.proto.Messages.ListItem;
import se.poochoo.proto.Messages.ListItem.TrafficType;
import se.poochoo.proto.Messages.Score;
import se.poochoo.proto.Messages.SelectionUserData;
import se.poochoo.proto.Messages.SmartListData;

public class DepartureSelector {

  private DataSelector dataSelectorForMetroDeparture(long sid, int hash) {
    return DataSelector.newBuilder()
        .setSid(sid)
        .setResourceHash(hash)
        .build();
  }

  private SmartListData.Builder fromMetroDeparture(
      long sid, int hash, String stopName, MetroDeparture departure) {
    return SmartListData.newBuilder()
        .setSelector(dataSelectorForMetroDeparture(sid, hash))
        .setDisplayItem(ListItem.newBuilder()
            .setStopName(stopName)
            .setDepartureName(departure.getLine1())
            .setDepartureTime(departure.getMinute() + " min")
            .setMinutesLeft(departure.getMinute())
            .setTrafficType(TrafficType.METRO));
  }

  private DataSelector dataSelectorForDeparture(long sid, Departure departure) {
    String lineNumberAndDestionation = departure.showText(false);
    return DataSelector.newBuilder()
        .setSid(sid)
        .setResourceHash(lineNumberAndDestionation.hashCode())
        .build();
  }

  private SmartListData.Builder fromDeparture(long sid, String stopName, Departure departure) {
    TrafficTypes.TrafficType trafficType = TrafficTypes.trafficTypeFromDepartureName(
        departure.getLineNumber());
    return SmartListData.newBuilder()
        .setSelector(dataSelectorForDeparture(sid, departure))
        .setDisplayItem(ListItem.newBuilder()
            .setStopName(stopName)
            .setTrafficType(trafficType.trafficTypeProto)
            .setDepartureName(departure.getLineNumber() + " " + departure.getDestination())
            .setDepartureTime(departure.getDisplayTime())
            .setMinutesLeft(departure.getMinute()));
  }

  private void populateListWith(
      long sid,
      StopDepartures stopDepartures,
      List<SmartListData.Builder> list,
      Score.Builder scoreProtoType) {
    MetroDepartures metroDepartures = stopDepartures.getMetroDepartures();
    Departures departures = stopDepartures.getDepartures();
    if (metroDepartures != null) {
      ArrayList<Departure> metroDepartureList = metroDepartures.getDepartures();
      for (int i = 0; i < metroDepartureList.size(); i++) {
        // TODO: Fix this nasty cast.
        SmartListData.Builder listData = fromMetroDeparture(
            sid, i, metroDepartures.getStopAreaName(),(MetroDeparture)metroDepartureList.get(i));
        if (scoreProtoType != null) {
          listData.getDisplayItemBuilder().setScore(scoreProtoType);
        }
        list.add(listData);
      }
    }
    if (departures != null) {
      ArrayList<Departure> departureList = departures.getDepartures();
      for (int i = 0; i < departureList.size(); i++) {
        SmartListData.Builder listData = fromDeparture(
            sid, departures.getStopAreaName(), departureList.get(i));
        if (scoreProtoType != null) {
          listData.getDisplayItemBuilder().setScore(scoreProtoType);
        }
        list.add(listData);
      }
    }
  }

  public List<SmartListData.Builder> selectFromDepartures(Map<Long, StopDepartures> allDepartures,
      List<SelectionUserData> userData, Score.Builder scoreProtoType) {
    List<SmartListData.Builder> list = new ArrayList<SmartListData.Builder>();
    for (Map.Entry<Long, StopDepartures> departureEntry : allDepartures.entrySet()) {
      populateListWith(departureEntry.getKey(), departureEntry.getValue(), list, scoreProtoType);
    }
    Collections.sort(list, new SmartListDataComparator(userData, scoreProtoType));
    return list;
  }
}
