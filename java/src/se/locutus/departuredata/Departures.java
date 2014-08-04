package se.locutus.departuredata;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

import org.w3c.dom.Document;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import com.google.common.base.Preconditions;
import com.google.common.collect.ImmutableSet;
import com.google.common.collect.Lists;
import com.google.common.collect.Sets;

import se.locutus.connection.DocumentManager;
import se.locutus.db.PositionQuery;
import se.locutus.db.PositionMapping;
import se.locutus.db.SQLWrapper;
import se.locutus.db.TrafficTypes.TrafficType;
import se.locutus.util.Clock;
import se.locutus.util.Constants;
import se.locutus.util.Content;
import se.locutus.util.Debug;
import se.poochoo.Statistics;
import se.poochoo.VariableValues;
import se.poochoo.VariableValues.Variable;
import se.poochoo.proto.Messages.DataSelector;

public class Departures {
  public static boolean FILTER_EXPIRED_DEPARTURES = true;
  protected ArrayList<Departure> departures = new ArrayList<Departure>();
  private HashMap<Integer, Departure> departuresMap = new HashMap<Integer, Departure>();
  protected long createTime;
  protected long sid;
  protected String stopAreaName;

  public Departures(long sid) {
    this.sid = sid;
    String uri = buildURI(sid);
    Document doc = DocumentManager.getInstance().getDocumentForUri(uri);
    createTime = Clock.currentTimeMillis();
    NodeList nodes = doc.getElementsByTagName("DPS");
    Node main = nodes.item(0);
    nodes = main.getChildNodes();

    boolean addedTrafficType = false;
    for (int i =0; i<nodes.getLength(); i++) {
      Node node = nodes.item(i);
      if (node.getNodeName().equals("LatestUpdate")) {
        // TODO: Save update time?
      } else {
        TrafficType trafficType = fromNodeName(node.getNodeName());
        addedTrafficType |= parseDep(node.getChildNodes(), trafficType);
      }
    }
    // TODO: There is no need to do this...
    Collections.sort(departures);
    for (Departure departure : departures) {
      int hashCode = (departure.getLineNumber() + " " + departure.getDestination()).hashCode();
      if (departuresMap.get(hashCode) == null) {
        departuresMap.put(hashCode, departure);
      }
    }
    checkForNewDepartures(addedTrafficType);
  }

  protected void checkForNewDepartures(boolean force) {
    if (!SQLWrapper.isEnabled()) {
      return;
    }
    if (departures.size() > 0) {
      PositionMapping mapping =
          Preconditions.checkNotNull(PositionQuery.getAndVerifyMapping(sid));
      if (force 
          || VariableValues.getEnabledState(Variable.UPDATE_DEPARTURES_ON_EACH_LOAD)
          || mapping.getDepartureCount() < departures.size()) {
        Set<String> departureSet = Sets.newHashSet();
        for (Departure departure : departures) {
          String str =
              "'" + departure.getLineNumber() + " " + departure.getDestination() + "'";
          departureSet.add(str);
        }
        departureSet.remove("' '");
        if (departureSet.size() > 0) {
          Statistics.report("updateStopDeparturesOnLoad");
          mapping.storeDepartures(departureSet, true);
        }
      }
    }
  }

  private static TrafficType fromNodeName(String name) {
    if ("Buses".equals(name)) {
      return TrafficType.BUS;
    } else if ("Trains".equals(name)) {
      return TrafficType.TRAIN;
    } else if ("Trams".equals(name)) {
      return TrafficType.TRAM;
    } else if ("Metros".equals(name)) {
      return TrafficType.METRO;
    }
    return TrafficType.UNKOWN;
  }

  protected Departures() {
  }

  private boolean parseDep(NodeList list, TrafficType type) {
    boolean addedTrafficType = false;
    PositionMapping mapping = PositionQuery.getAndVerifyMapping(sid);
    for (int i = 0; i < list.getLength(); i++) {
      Node n = list.item(i);
      if (!n.getNodeName().startsWith("#"))  {
        if( n.getNodeName().equals("fromErrorMessage")) {
          throw new RuntimeException(n.getTextContent()); 
        }
        Departure departure = new Departure(n, sid, stopAreaName == null, type);
        Debug.printFormat(getClass(), "Type: %s, Departure: %s", type, departure);
        // Extract the StopareaName from a single departure.
        if (departure.hasStopAreaName()) {
          stopAreaName = departure.getStopAreaName();
        }
        departures.add(departure);
        if (mapping != null && !mapping.hasTrafficType(type)) {
          mapping.setTrafficTypeWriteThrough(type);
          addedTrafficType = true;
        }
      }
    }
    return addedTrafficType;
  }

  public void getAllDeparturesJSON(HashMap<String, Object> map, boolean rtonly) {
    PositionMapping mapping = PositionQuery.getAndVerifyMapping(sid);
    ArrayList<String> cachedDeps = rtonly ? Lists.<String>newArrayList() :  mapping.getDepartures();
    // We need a TreeSet to keep good sorting.
    TreeSet<String> sortedDepartureSet = Sets.newTreeSet(cachedDeps);

    boolean update = false;
    for (Departure departure : departures) {
      String str =
          "'" + departure.getLineNumber() + " " + departure.getDestination() + "'";
      if (!"' '".equals(str) && !sortedDepartureSet.contains(str) && !rtonly) {
        update = true;
      }
      sortedDepartureSet.add(str);
    }

    Debug.printFormat(this.getClass(),
        "Found %s departures for %s. Update: %s",
        sortedDepartureSet.size(),
        sid,
        update);

    if (update) {
      Statistics.report("updateStopDepartures");
      mapping.storeDepartures(
          Sets.difference(sortedDepartureSet, ImmutableSet.copyOf(cachedDeps)),
          false);
    }

    ArrayList<String> ls = new ArrayList<String>();
    ls.addAll(sortedDepartureSet);
    map.put("allDep", ls);
  }
  /**
   * Return JSON data for the widget. 
   * @param departures an array of string on the format "94 Frihamnen"
   * @return
   */
  public Departure getJSON(String[] deps, boolean small, 
      HashMap<String, Object> map, int minsec, String tts) {

    int scale = 0;
    long cTime = Clock.currentTimeMillis();

    ArrayList<Departure> dep = new ArrayList<Departure>();
    PositionMapping m = PositionQuery.getAndVerifyMapping(sid);
    for (int i = 0; i < departures.size(); i++) {
      Departure departure = departures.get(i);
      if (m != null &&
          departure.LineNumber != null && 
          departure.LineNumber.startsWith("3")) {
        m.checkTrains(departure);
      }
      if (FILTER_EXPIRED_DEPARTURES && 
          cTime > (departure.getExpectedTime() + 30*1000)) {
        continue;
      }
      for (int j = 0; j < deps.length; j++) {
        if (departures.get(i).matchesString(deps[j])) {
          dep.add(departures.get(i));
        }
      }
    }

    if (dep.size() == 0) {
      Content.noTraffic(map);
      return null;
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

  private static String buildURI(long siteId) {
    StringBuilder b = new StringBuilder(Constants.URI_REALTIME);
    b.append(siteId);
    b.append("&timeWindow=60");
    return b.toString();
  }

  private boolean hasExpiresZeroDepartures(long time) {
    int cacheSeconds = VariableValues.getCurrentScoreFor(Variable.CACHE_TIME_HAS_DEPARTURES);
    PositionMapping mapping = PositionQuery.getAndVerifyMapping(sid);
    if (mapping.getDepartureCount() == 0) {
      Statistics.report("zeroDepartureCountCheckHasNoDepartures");
      cacheSeconds = VariableValues.getCurrentScoreFor(Variable.CACHE_TIME_NO_DEPARTURES);
    } else {
      Statistics.report("zeroDepartureCountCheckHasDepartures");
    }
    return time > createTime + (cacheSeconds * 1000);
  }

  public boolean hasExpired(List<DataSelector> selectors) {
    long time = Clock.currentTimeMillis();

    if (departures.size() == 0) {
      return hasExpiresZeroDepartures(time);
    }

    if (selectors == null || selectors.size() == 0) {
      Departure d = departures.get(0);
      return d.hasExpired(time);
    }

    boolean found = false;
    for (DataSelector selector : selectors) {
      Departure d = departuresMap.get(selector.getResourceHash());
      if (d != null) {
        found = true;
        if (d.hasExpired(time)) {
          return true;
        }
      }
    }
    if (found == false) {
      return time > this.createTime + (30*1000);
    }
    return false;
  }

  public boolean hasExpired(String[] deps) {
    long time = Clock.currentTimeMillis();

    if (departures.size() == 0) {
      return hasExpiresZeroDepartures(time);
    }

    if (deps == null || deps.length == 0) {
      Departure d = departures.get(0);
      return d.hasExpired(time);
    }

    boolean found = false;
    for (int i = 0; i< deps.length; i++) {
      int hashCode = deps[i].hashCode();
      Departure d = departuresMap.get(hashCode);
      if (d != null) {
        found = true;
        if (d.hasExpired(time)) {
          return true;
        }
      }
    }

    if (found == false) {
      return time > this.createTime + (30*1000);
    }
    return false;
  }

  /**
   * When this data was fetched from the server.
   */
  public long getCreateTime() {
    return createTime;
  }

  public ArrayList<Departure> getDepartures() {
    return departures;
  }

  @Override
  public String toString() {
    return this.departures.toString();
  }

  public String getStopAreaName() {
    return stopAreaName;
  }

}
