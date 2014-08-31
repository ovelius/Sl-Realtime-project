package se.poochoo;

import java.util.concurrent.TimeUnit;

import se.locutus.departuredata.MetroDepartureData;
import se.locutus.departuredata.StopDepartureData;
import se.poochoo.VariableValues.Variable;
import se.poochoo.function.Functions;
import se.poochoo.function.Functions.HoursMinuteFormat;
import se.poochoo.function.Functions.SecondsSinceLoaded;
import se.poochoo.function.Functions.SecondsUntilDepartureFunction;
import se.poochoo.proto.Messages.DataSelector;
import se.poochoo.proto.Messages.ListItem;
import se.poochoo.proto.Messages.SmartListData;

import com.google.common.base.Strings;
import com.google.common.collect.ImmutableList;
import com.google.inject.Inject;
import com.google.inject.Singleton;

@Singleton
public class Adapter {
  private final SecondsUntilDepartureFunction secondsFunction;
  private final SecondsSinceLoaded secondsLoadTimeFunction;
  private final HoursMinuteFormat hourMinuteFormat;
  private final ColorAdapter colorAdapter;

  @Inject
  public Adapter(
      SecondsUntilDepartureFunction secondsFunction,
      SecondsSinceLoaded secondsLoadTimeFunction,
      HoursMinuteFormat hourMinuteFormat,
      ColorAdapter colorAdapter) {
    this.secondsFunction = secondsFunction;
    this.secondsLoadTimeFunction = secondsLoadTimeFunction;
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
    Long secondsLeft =
        secondsFunction.apply(data) - secondsLoadTimeFunction.apply(data);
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
    }
    return builder;
  }

  public static DataSelector dataSelectorForDeparture(
      long sid, MetroDepartureData data) {
    StringBuilder sb = new StringBuilder(data.getLineNumber());
    sb.append(" ");
    sb.append(data.getDestination());
    return DataSelector.newBuilder()
        .setSid(sid)
        .setResourceHash((sb.toString()).hashCode())
        .build();
  }

  private String buildDepatureTime(long minutes, String hhmm) {
    StringBuilder sb = new StringBuilder();
    sb.append(minutes);
    sb.append(" min");
    if (VariableValues.getEnabledState(Variable.USE_MIXED_TIMES)) {
      sb.append(" (");
      sb.append(hhmm);
      sb.append(")");
    }
    return sb.toString();
  }
}
