package se.locutus.db;

import java.util.HashMap;

import se.poochoo.proto.Messages.ListItem;

public class TrafficTypes {
  public enum TrafficType {
    METRO_CHECKED(ListItem.TrafficType.UNKOWN,  0x1, new String[] {}),
    METRO(ListItem.TrafficType.METRO,  0x2, new String[] {}),
    TRAIN(ListItem.TrafficType.TRAIN, 0x4, new String[] {"34", "35", "36", "37", "38"}),
    TRAM(ListItem.TrafficType.TRAM, 0x8, new String[] {"22", "27", "28", "29"}),
    BUS(ListItem.TrafficType.BUS, 0x10, new String[] {}),
    // Fixme!
    SHIP(ListItem.TrafficType.TRAIN, 0x20, new String[] {}),
    UNKOWN(ListItem.TrafficType.UNKOWN, 0x0, new String[] {});

    public final int mask;
    public final String[] lineNumbers;
    public final ListItem.TrafficType trafficTypeProto;
    private TrafficType(ListItem.TrafficType trafficTypeProto, int mask, String[] lineNumbers) {
      this.trafficTypeProto = trafficTypeProto;
      this.mask = mask;
      this.lineNumbers = lineNumbers;
    }
  }

  private final static HashMap<String, TrafficType> trafficTypePrefixMap =
      new HashMap<String, TrafficType>();

  static {
    for (TrafficType trafficType : TrafficType.values()) {
      for (String departurePrefix : trafficType.lineNumbers) {
        trafficTypePrefixMap.put(departurePrefix, trafficType);
      }
    }
  }

  public static TrafficType trafficTypeFromDepartureName(String name) {
    if (name.startsWith("'")) {
      name = name.substring(1);
    }
    String[] departureSplit = name.split(" ");
    TrafficType type = trafficTypePrefixMap.get(departureSplit[0]);
    if (type != null) {
      return type;
    } else {
      return TrafficType.BUS;
    }
  }

  public static TrafficType fromMask(int mask) {
    for (TrafficType trafficType : TrafficType.values()) {
      if (trafficType.mask == mask) {
        return trafficType;
      }
    }
    return TrafficType.UNKOWN;
  }

  public static TrafficType fromString(String TransportMode) {
    return TrafficType.valueOf(TransportMode);
  }
}
