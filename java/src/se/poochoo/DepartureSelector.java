package se.poochoo;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import se.locutus.departuredata.Departure;
import se.locutus.departuredata.Departures;
import se.locutus.departuredata.MetroDeparture;
import se.locutus.departuredata.MetroDepartures;
import se.poochoo.DepartureFetcher.StopDepartures;
import se.poochoo.comparators.SmartListDataComparator;
import se.poochoo.proto.Messages.DataSelector;
import se.poochoo.proto.Messages.ListItem;
import se.poochoo.proto.Messages.ListItem.TrafficType;
import se.poochoo.proto.Messages.SelectionDeviceData;
import se.poochoo.proto.Messages.SelectionUserData;
import se.poochoo.proto.Messages.SmartListData;
import se.poochoo.proto.Messages.SmartRequest;

public class DepartureSelector {

  private DataSelector dataSelectorForMetroDeparture(long sid, int hash) {
    return DataSelector.newBuilder()
        .setSid(sid)
        .setResourceHash(hash)
        .setMetro(true)
        .build();
  }

  private SmartListData.Builder fromMetroDeparture(
      long sid, int hash, String stopName, MetroDeparture departure,
      long createTime) {
    int minuteLeft = departure.getMinute();
    if (minuteLeft < 0) {
      minuteLeft = 0;
    }
    String departureTime =  departure.getMinutes(createTime, false);
    return SmartListData.newBuilder()
        .setSelector(dataSelectorForMetroDeparture(sid, hash))
        .setDisplayItem(ListItem.newBuilder()
            .setStopName(stopName)
            .setDepartureName(departure.getLine1())
            .setDepartureTime(departureTime)
            .setMinutesLeft(minuteLeft)
            .setTrafficType(TrafficType.METRO));
  }

  private DataSelector dataSelectorForDeparture(long sid, Departure departure) {
    return DataSelector.newBuilder()
        .setSid(sid)
        .setResourceHash((departure.getLineNumber() + " " + departure.getDestination()).hashCode())
        .build();
  }

  private SmartListData.Builder fromDeparture(long sid, String stopName, Departure departure) {
    return SmartListData.newBuilder()
        .setSelector(dataSelectorForDeparture(sid, departure))
        .setDisplayItem(ListItem.newBuilder()
            .setStopName(stopName)
            .setTrafficType(departure.getTrafficType().trafficTypeProto)
            .setDepartureName(departure.getLineNumber() + " " + departure.getDestination())
            .setDepartureTime(departure.getDisplayTime())
            .setMinutesLeft(departure.getMinute()));
  }

  private void populateListWith(
      long sid,
      StopDepartures stopDepartures,
      List<SmartListData.Builder> list) {
    MetroDepartures metroDepartures = stopDepartures.getMetroDepartures();
    Departures departures = stopDepartures.getDepartures();
    if (metroDepartures != null) {
      ArrayList<Departure> metroDepartureList = metroDepartures.getDepartures();
      for (int i = 0; i < metroDepartureList.size(); i++) {
        // TODO: Fix this nasty cast.
        SmartListData.Builder listData = fromMetroDeparture(
            sid, i, metroDepartures.getStopAreaName(),(MetroDeparture)metroDepartureList.get(i),
            metroDepartures.getCreateTime());
        list.add(listData);
      }
    }
    if (departures != null) {
      ArrayList<Departure> departureList = departures.getDepartures();
      for (int i = 0; i < departureList.size(); i++) {
        SmartListData.Builder listData = fromDeparture(
            sid, departures.getStopAreaName(), departureList.get(i));
        if (listData != null) {
          list.add(listData);
        }
      }
    }
  }

  public List<SmartListData.Builder> selectFromDepartures(Map<Long, StopDepartures> allDepartures,
      SmartRequest request, boolean debugScore) {
    SelectionUserData userData = request.getUserSelection();
    SelectionDeviceData deviceData = request.getDeviceData();

    List<SmartListData.Builder> list = new ArrayList<SmartListData.Builder>();
    for (Map.Entry<Long, StopDepartures> departureEntry : allDepartures.entrySet()) {
      populateListWith(departureEntry.getKey(), departureEntry.getValue(), list);
    }
    Collections.sort(list, new SmartListDataComparator(
        userData, deviceData, request.getSearchQuery(), debugScore));
    return list;
  }
}
