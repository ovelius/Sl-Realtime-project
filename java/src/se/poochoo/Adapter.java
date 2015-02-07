package se.poochoo;

import java.util.concurrent.TimeUnit;

import se.locutus.db.PositionMapping;
import se.locutus.departuredata.DepartureData;
import se.locutus.departuredata.DeviationData;
import se.locutus.departuredata.MetroDepartureData;
import se.locutus.departuredata.StopDepartureData;
import se.poochoo.function.Functions;
import se.poochoo.function.Functions.HoursMinuteFormat;
import se.poochoo.function.Functions.SecondsUntilDepartureFunction;
import se.poochoo.proto.Messages.DataSelector;
import se.poochoo.proto.Messages.ListItem;
import se.poochoo.proto.Messages.SmartListData;
import se.poochoo.proto.Messages.StopInformation;

import com.google.common.base.Strings;
import com.google.common.collect.ImmutableList;
import com.google.inject.Inject;
import com.google.inject.Singleton;

@Singleton
public class Adapter {
  private final SecondsUntilDepartureFunction secondsFunction;
  private final HoursMinuteFormat hourMinuteFormat;
  private final ColorAdapter colorAdapter;

  @Inject
  public Adapter(
      SecondsUntilDepartureFunction secondsFunction,
      HoursMinuteFormat hourMinuteFormat,
      ColorAdapter colorAdapter) {
    this.secondsFunction = secondsFunction;
    this.hourMinuteFormat = hourMinuteFormat;
    this.colorAdapter = colorAdapter;
  }

  public ImmutableList<SmartListData.Builder> getAllFrom(
      StopDepartureData data) {
    ImmutableList.Builder<SmartListData.Builder> builder =
        ImmutableList.builder();
    for (MetroDepartureData departureData : data.getDepartureData()) {
      builder.add(fromDeparture(departureData));
    }
    for (MetroDepartureData departureData : data.getMetroData()) {
      builder.add(fromDeparture(departureData));
    }
    return builder.build();
  }

  private SmartListData.Builder fromDeparture(MetroDepartureData data) {
    Long secondsLeft = secondsFunction.apply(data);
    String hhmm = hourMinuteFormat.apply(secondsLeft);
    String departureTime = buildDepatureTime(
        TimeUnit.SECONDS.toMinutes(secondsLeft),
        hhmm);
    String platformMessage = data.getPlatformMessage();
    SmartListData.Builder builder = SmartListData.newBuilder()
        .setSelector(dataSelectorForDeparture(data.getSiteId(), data))
        .setDisplayItem(ListItem.newBuilder()
            .setDepartureColor(colorAdapter.colorFor(data))
            .setStopName(data.getStopAreaName())
            .setTrafficType(data.getTrafficType().trafficTypeProto)
            .setDepartureName(Functions.DEPARTURE_NAME.apply(data))
            .setDepartureTime(departureTime)
            .setRealtime(data.isRealtime())
            .setSecondsLeft(secondsLeft.intValue()));
    if (!Strings.isNullOrEmpty(platformMessage)) {
      builder.getDisplayItemBuilder().setDepartureMessage(platformMessage);
    } else if (data instanceof DepartureData) {
      ImmutableList<DeviationData> deviationData = ((DepartureData) data).getDeviations();
      if (!deviationData.isEmpty()) {
        builder.getDisplayItemBuilder().setDepartureMessage(deviationData.get(0).getText());
      }
    }
    return builder;
  }

  public static DataSelector dataSelectorForDeparture(
      long sid, MetroDepartureData data) {
    return DataSelector.newBuilder()
        .setSid(sid)
        .setResourceHash(Functions.DEPARTURE_DATA_HASH.apply(data))
        .build();
  }

  public static StopInformation stopInformationFromPositionMapping(PositionMapping mapping) {
    return StopInformation.newBuilder()
        .setLat(mapping.getLat())
        .setLng(mapping.getLng())
        .setSid(mapping.getSid())
  	    .setShortName(mapping.getName())
  	    .setLongtName(mapping.getSpecificName())
  	    .build();
  }

  private String buildDepatureTime(long minutes, String hhmm) {
    StringBuilder sb = new StringBuilder();
    sb.append(minutes);
    sb.append(" min");
    sb.append(" (");
    sb.append(hhmm);
    sb.append(")");
    return sb.toString();
  }
}
