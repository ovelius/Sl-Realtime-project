package se.locutus.db;

import java.util.HashMap;

public class TrafficTypes {
  public enum TrafficType {
    METRO(0x2, new String[] {}),
    TRAIN(0x4, new String[] {"34", "35", "36", "37", "38"}),
    TRAM(0x8, new String[] {"22", "27", "28", "29"}),
    BUS(0x16, new String[] {}),
    UNKOWN(0x0, new String[] {});

    public int mask;
    public String[] lineNumbers; 
    private TrafficType(int mask, String[] lineNumbers) {
      this.mask = mask;
      this.lineNumbers = lineNumbers;
    }
  }

  private static HashMap<String, TrafficType> trafficTypePrefixMap =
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
    if (departureSplit.length == 1) {
      return TrafficType.UNKOWN;
    }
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
}
