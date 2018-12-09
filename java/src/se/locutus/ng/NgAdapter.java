package se.locutus.ng;

import java.util.HashMap;
import java.util.Map;

import javax.inject.Inject;

import com.google.common.collect.ImmutableList;

import se.locutus.db.TrafficTypes;
import se.locutus.db.TrafficTypes.TrafficType;
import se.locutus.departuredata.DepartureData;
import se.locutus.proto.Ng;
import se.locutus.proto.Ng.WidgetLoadResponseData;
import se.poochoo.ColorAdapter;
import se.poochoo.LegacyAdapter;
import se.poochoo.function.Functions;
import se.poochoo.function.Functions.SecondsUntilDepartureFunction;

public final class NgAdapter {
  private final ColorAdapter colorAdapter;
  private final Functions.SecondsUntilDepartureFunction secondsUntilDeparture;
 
  @Inject
  public NgAdapter(ColorAdapter colorAdapter,
      SecondsUntilDepartureFunction secondsUntilDeparture) {
    this.secondsUntilDeparture = secondsUntilDeparture;
    this.colorAdapter = colorAdapter;
  }
 
  public Ng.DepartureData toProtoDepatureData(DepartureData data) {
    return Ng.DepartureData.newBuilder()
        .setDirectionId(data.getJourneyDirection())
        .setColor(this.colorAdapter.colorFor(data))
        .setCanonicalName(canonicalName(data))
        .setTrafficType(typeAdapter.get(data.getTrafficType()))
        .setGroupOfLineId(data.getGroupOfLineId())
        .build();     
  }
  
  private static Map<TrafficTypes.TrafficType, Ng.NgTrafficType> typeAdapter = new HashMap<>();
  
  static {
    typeAdapter.put(TrafficTypes.TrafficType.BUS, Ng.NgTrafficType.BUS);
    typeAdapter.put(TrafficTypes.TrafficType.METRO, Ng.NgTrafficType.METRO);
    typeAdapter.put(TrafficTypes.TrafficType.SHIP, Ng.NgTrafficType.BOAT);
    typeAdapter.put(TrafficTypes.TrafficType.TRAIN, Ng.NgTrafficType.TRAIN);
    typeAdapter.put(TrafficTypes.TrafficType.TRAM, Ng.NgTrafficType.TRAM);
    typeAdapter.put(TrafficTypes.TrafficType.UNKOWN, Ng.NgTrafficType.UNKNOWN_TRAFFIC_TYPE);
  }
  
  // Force time to be displayed in minutes below this number of minutes left.
  private static final int MAX_MINUTES = 20;
  
  public void toWidgetLoadData(ImmutableList<DepartureData> dataList, 
      WidgetLoadResponseData.Builder builder) {
    DepartureData data = dataList.get(0);
    builder.setLine1(canonicalName(data));
    builder.setMinutes(LegacyAdapter.getMinutes(data, secondsUntilDeparture, false, MAX_MINUTES));
    builder.setColor(colorAdapter.colorFor(data));
    // WTF?
    int seconds = (int) (1 * secondsUntilDeparture.apply(data));
    builder.setSeconds(seconds);
    
    StringBuilder line2 = new StringBuilder();
    for (int i = 1; i<dataList.size(); i++) {
      if (i > 4) break;
      line2.append(LegacyAdapter.toDisplayText(dataList.get(i), secondsUntilDeparture, false, MAX_MINUTES));
      if (i != dataList.size()-1 && i != 4) {
        line2.append(",  ");
      }
    }
    builder.setLine2(line2.toString());
  }

  private String canonicalName(DepartureData data) {
    return String.format("%s %s", data.getLineNumber(), data.getDestination());
  }
}
