package se.poochoo;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

import se.locutus.PositionMappingProvider;
import se.locutus.db.PositionMapping;
import se.locutus.departuredata.DepartureData;
import se.locutus.departuredata.StopDepartureData;
import se.locutus.util.Content;
import se.locutus.util.Debug;
import se.poochoo.comparators.DepartureDataComparator;
import se.poochoo.function.Functions;

import com.google.common.base.Preconditions;
import com.google.common.collect.FluentIterable;
import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableSet;
import com.google.common.collect.ImmutableSetMultimap;
import com.google.common.collect.Lists;
import com.google.common.collect.Sets;
import com.google.inject.Inject;

public class LegacyAdapter {

  @Inject
  private PositionMappingProvider positionMappingProvider;
  @Inject
  private Functions.SecondsUntilDepartureFunction secondsUntilDeparture;
  @Inject
  private DepartureDataComparator comparator;

  /**
   * Puts all departures stored in the stop in the key "allDep" 
   */
  public void putAllDepartures(StopDepartureData data,
      Map<String, Object> map, boolean realtimeOnly) {
    List<String> departures = Lists.newArrayList();
    PositionMapping mapping = positionMappingProvider.getForSid(data.getSid());
    if (!realtimeOnly) {
      departures = mapping.getDeparturesLegacy();
    }
    // TreeSet for sorting.
    TreeSet<String> sortedDepartureSet = Sets.newTreeSet(departures);
    for (DepartureData stopData : data.getDepartureData()) {
      String departureString = String.format(
          "'%s %s'", stopData.getLineNumber(), stopData.getDestination());
      sortedDepartureSet.add(departureString);
    }
    mapping.addToMap(map);
    map.put("allDep", Lists.newArrayList(sortedDepartureSet));
  }

  /**
   * Format keys for showing in widget.
   * @param data
   * @param map
   * @param dep
   * @param small
   * @param minsec
   * @param tts
   */
  public void getDeparturesMap(
      StopDepartureData data,
      Map<String, Object> map,
      ImmutableSet<String> deps, boolean small, int minsec, String tts) {
    ImmutableList<DepartureData> filteredData = FluentIterable
        .from(data.getDepartureData())
        .filter(new Functions.MatchesDepartureString(deps))
        .toSortedList(comparator);
    Debug.printFormat(getClass(), "Filtered data to %s for %s", filteredData.size(), deps);
    buildMapFromDepartureList(filteredData, map, small, minsec, tts);
  }

  private void buildMapFromDepartureList(
      ImmutableList<DepartureData> filteredData,
      Map<String, Object> map,
      boolean small, int minsec,
      String tts) {
    if (filteredData.isEmpty()) {
      Statistics.report(getClass(), "NoTraffic");
      Content.noTraffic(map);
      return;
    }
    Statistics.report(getClass(), "HasTraffic");
    Statistics.report(getClass(), "FilteredDataItemsReturned", filteredData.size());

    if (filteredData.size() > 1) {
      long secondsBetween = secondsBetween(filteredData.get(0), filteredData.get(1));
      if (secondsBetween > 0 && secondsBetween < 3600) {
        map.put("scale", secondsBetween / 60);
      }
    }

    putLine1(filteredData.get(0), map, small, minsec, tts);

    StringBuilder line2 = new StringBuilder();
    for (int i = 1; i<filteredData.size(); i++) {
      if (i > 4) break;
      line2.append(toDisplayText(filteredData.get(i), this.secondsUntilDeparture, small, -1));
      if (i != filteredData.size()-1 && i != 4) {
        if (small)
          line2.append(",");
        else
          line2.append(",  ");
      }
    }
    map.put("line2", line2);
    map.put("dataAge", "0");
  }

  public void getMetroJSON(
      StopDepartureData data,
      HashMap<String, Object> map,
      int index, boolean small, String tts) {
    ImmutableSetMultimap<Integer, DepartureData> metros = data.getMetroByGroupId();
    ArrayList<Integer> sortedKeys = Lists.newArrayList(metros.keySet());
    int max = -1;
    if (!sortedKeys.isEmpty()) {
      Collections.sort(sortedKeys);
      max = sortedKeys.get(sortedKeys.size() - 1);
    }
    if (index == -1) {
      PositionMapping mapping = positionMappingProvider.getForSid(data.getSid());
      ArrayList<String> subwayNames = Lists.newArrayList();
      for (int i = 0; i < max + 1; ++i) {
        subwayNames.add(
            String.format("'%s'",
            buildCombinedStringFrom(metros.get(i))));
      }
      mapping.addToMap(map);
      map.put("subwayNames", subwayNames);
    } else {
      ImmutableSet<DepartureData> items = metros.get(index);
      if (!items.isEmpty()) {
        buildMapFromDepartureList(
            FluentIterable.from(items).toSortedList(comparator), map, small, 1, tts);
      } else {
        if (index > max) {
          Statistics.report(getClass(), "NoMetroTrafficShowHint");
          Content.noTrafficHint(map);
        } else {
          Statistics.report(getClass(), "NoMetroTraffic");
          Content.noTraffic(map);
        }
      }
    }
  }

  private String buildCombinedStringFrom(Collection<DepartureData> items) {
    StringBuilder sb = new StringBuilder();
    for (DepartureData item : items) {
      sb.append(String.format("%s %s, ", item.getLineNumber(), item.getDestination()));
    }
    return sb.toString();
  }

  private void putLine1(DepartureData data,
      Map<String,Object> map,
      boolean small, int minsec, String tts) {
    map.put("min", getMinutes(data, secondsUntilDeparture, small, -1));
    //  if (tts != null)
    //  map.put("tts", this.getTTS(tts, map.get("min").toString()));
    if (!small) {
      map.put("line1", String.format("%s %s", data.getLineNumber(), data.getDestination()));
    } else {
      map.put("line1", data.getDestination());
    }
    if (data.isRealtime()) {
      long seconds = secondsUntilDeparture.apply(data);
      if (seconds < minsec && seconds > 0) {
        if (small)
          map.put("secs", String.format("%ss", seconds));
        else
          map.put("secs", String.format("%s sek", seconds));
      }
    }
  }

  public static String getMinutes(DepartureData data,
      Functions.SecondsUntilDepartureFunction secondsFunction, boolean small, int maxMinutes) {
    if (data.getDisplayTime().contains(":") && maxMinutes <= 0) {
      return data.getDisplayTime();
    }
    long minutes = secondsFunction.apply(data) / 60;
    // Show this as displayTime.
    if (minutes > maxMinutes && data.getDisplayTime().contains(":")) {
      return data.getDisplayTime();
    }
    
    Preconditions.checkState(minutes > -2, "Invalid minutesLeft: %s\n%s", minutes, data);
    StringBuilder sb = new StringBuilder();
    if (minutes == 0) {
      return "Nu";
    }
    if (small) {
      sb.append(String.format("%sm", minutes));
    } else {
      sb.append(String.format("%s min", minutes));
    }
    if (data.isRealtime()) {
      sb.append(".");
    }
    return sb.toString();
  }

  public static String toDisplayText(DepartureData data,
      Functions.SecondsUntilDepartureFunction secondsFunction, boolean small, int maxMinutes) {
    String timeString = getMinutes(data, secondsFunction, small, maxMinutes);
    return small
        ? String.format("%s %s", data.getDestination(), timeString)
        : String.format("%s %s %s", data.getLineNumber(), data.getDestination(), timeString);
  }

  private long secondsBetween(
      DepartureData departureData1,
      DepartureData departureData2) {
    return secondsUntilDeparture.apply(departureData2)
        - secondsUntilDeparture.apply(departureData1);
  }

  /*
  public String getTTS(String lang, String min){
    if( lang.equals("sv"))
      return this.getSweTTS(min);
    else if( lang.equals("en"))
      return this.getEngTTS(min);
    else
      return this.getEngTTS(min);
  }

  public String getEngTTS(String min) {
    if( this.minutes < 0) {
      return "line "+this.LineNumber+" departs at "+this.DisplayTime.replace(":",  " ");
    } else {
      if( min.endsWith("m"))
        min = min.substring(0,min.length()-1)+" minutes";
      else
        min = min.replace("min", "minutes").replace("Nu","now");

      if( min.equals("now"))
            return "line "+this.LineNumber+" departs "+min;
          else
            return "line "+this.LineNumber+" departs in "+min;
    }
  }

  public String getSweTTS(String min) {
    if( this.minutes < 0) {
      return "linje "+this.LineNumber+" mot "+this.Destination+" avgår klockan "+this.DisplayTime.replace(":",  " och ");
    } else {
      if( min.endsWith("m"))
        min = min.substring(0,min.length()-1)+" minuter";
      else
        min = min.replace("min", "minuter");

      if( min.equals("Nu"))
        return "linje "+this.LineNumber+" mot "+this.Destination+" avgår "+min;
      else
        return "linje "+this.LineNumber+" mot "+this.Destination+" avgår om "+min;
    }
  } */
}
