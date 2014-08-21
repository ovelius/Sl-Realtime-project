package se.poochoo;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.TreeSet;

import se.locutus.db.PositionMapping;
import se.locutus.db.PositionQuery;
import se.locutus.departuredata.Departure;
import se.locutus.departuredata.Departures;
import se.locutus.departuredata.MetroDepartureData;
import se.locutus.departuredata.StopDepartureData;
import se.locutus.util.Clock;
import se.locutus.util.Content;
import se.locutus.util.Functions;

import com.google.common.collect.FluentIterable;
import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableSet;
import com.google.common.collect.Lists;
import com.google.common.collect.Sets;
import com.google.inject.Inject;

public class LegacyAdapter {

  @Inject
  private PositionQuery positionQuery;

  public void putAllDepartures(StopDepartureData data,
      Map<String, Object> map, boolean realtimeOnly) {
    ArrayList<String> departures = Lists.newArrayList();
    PositionMapping mapping = positionQuery.getAndVerifyMapping(data.getSid());
    if (!realtimeOnly) {
      departures = mapping.getDepartures();
    }
    // TreeSet for sorting.
    TreeSet<String> sortedDepartureSet = Sets.newTreeSet(departures);
    for (MetroDepartureData stopData : data.getAllData()) {
      String departureString = String.format(
          "'%s %s'", stopData.getLineNumber(), stopData.getDestination());
      sortedDepartureSet.add(departureString);
    }
    mapping.addToMap(map);
    map.put("allDep", Lists.newArrayList(sortedDepartureSet));
  }

  public void getDeparturesMap(
      StopDepartureData data,
      Map<String, Object> map,
      String[] dep, boolean small, int minsec, String tts) {
    int scale = 0;
    long cTime = Clock.currentTimeMillis();

    ImmutableList<MetroDepartureData> filteredData = FluentIterable
        .from(data.getAllData())
        .filter(new Functions.MatchesDepartureString(ImmutableSet.copyOf(dep)))
        .toList(); 
    PositionMapping m = positionQuery.getAndVerifyMapping(data.getSid());

    if (filteredData.isEmpty()) {
      Content.noTraffic(map);
      return;
    }

    if (dep.size() > 1) {
      scale = dep.get(1).getMinute()-dep.get(0).getMinute();
      scale = scale <=6 ? 6 : scale;
    }

      Departure dep1 = dep.get(0);
      dep1.putLine1(map, this.createTime, cTime, small, minsec, tts);

      StringBuilder line2 = new StringBuilder();
      for (int i = 1; i<dep.size(); i++) {
        if (i > 4) break;

        line2.append( dep.get(i).toDisplayText(createTime, small));
        if (i != dep.size()-1 && i != 4) {
          if (small)
            line2.append(",");
          else
            line2.append(",  ");
        }
      }

      map.put("line2", line2);
      if (scale != 0) {
          map.put("scale", scale);
      }
      map.put("dataAge", "0");
      return dep1;
    }
  }
}
