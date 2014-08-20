package se.locutus.db;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

import se.locutus.db.TrafficTypes.TrafficType;
import se.locutus.departuredata.StopSearchData.SingleStopData;
import se.locutus.util.Clock;
import se.locutus.util.Debug;
import se.locutus.util.ExceptionTracker;

import com.google.gson.Gson;
import com.google.inject.Inject;
import com.google.inject.Singleton;

@Singleton
public class PositionQuery {
  private static String SMALL_BOX_QUERY = "SELECT sid FROM position WHERE smallbox = ? OR smallbox = ? OR smallbox = ? OR smallbox = ?";
  private static String LARGE_BOX_QUERY = "SELECT sid FROM position WHERE largebox = ? OR largebox = ? OR largebox = ? OR largebox = ?";
  private final PositionCache cacheInstance;

  @Inject
  public PositionQuery(PositionCache positionCache) {
    this.cacheInstance = positionCache;
  }

  public PositionMapping getAndVerifyMapping(long sid) {
    return getAndVerifyMapping(sid, null);
  }

  public PositionMapping getAndVerifyMapping(long sid, SingleStopData data) {
    return cacheInstance.getMapping(sid, data);
  }

  public ArrayList<PositionMapping> searchStopsByName(String search, int limit) {
    ArrayList<PositionMapping> stops = new ArrayList<PositionMapping>();
    String sql =
        "SELECT sid FROM position WHERE specificName like ? LIMIT " + limit;

    try {
      Connection connection = SQLWrapper.getConnection();
      PreparedStatement st = connection.prepareStatement(sql);
      st.setString(1, search + "%");
      ResultSet rs = st.executeQuery();
      while (rs.next()) {
        // PositionMapping mapping = new PositionMapping(rs);
        stops.add(cacheInstance.getMapping(rs.getLong("sid")));
      }
      connection.close();
    } catch (SQLException e) {
      ExceptionTracker.reportException(e);
      e.printStackTrace();
    }
    return stops;
  }

  public ArrayList<PositionMapping> searchStopsForDeparture(String search, int limit) {
    ArrayList<PositionMapping> stops = new ArrayList<PositionMapping>();
    String sql =
        "SELECT p.* FROM position p JOIN departures d ON p.sid = d.sid WHERE d.name like ? LIMIT " + limit;
    try {
      Connection connection = SQLWrapper.getConnection();
      PreparedStatement st = connection.prepareStatement(sql);
      st.setString(1, "'" + search + "%");
      ResultSet rs = st.executeQuery();
      while (rs.next()) {
        stops.add(cacheInstance.getMapping(rs.getLong("sid")));
      }
      connection.close();
    } catch (SQLException e) {
      ExceptionTracker.reportException(e);
      e.printStackTrace();
    }
    return stops;
  }

  public ArrayList<String> getAllStops(int limit, String search) {
    ArrayList<String> stops = new ArrayList<String>();
    String sql = "SELECT * FROM position LIMIT "+limit+";";
    if (search != null) {
      search = search.replaceAll("'", "\\'");
      sql  = "SELECT * FROM position WHERE specificName like '"+search+"%'";
    }

    try {
      Connection connection = SQLWrapper.getConnection();
      ResultSet rs = connection.createStatement().executeQuery(sql);
      while (rs.next()) {
       String q = "new google.maps.Marker({ map: map,"+
              "position: new google.maps.LatLng("+rs.getDouble("lat")+", "+rs.getDouble("lng")+"),"+
              "title: '"+rs.getString("name")+"'});";
       stops.add(q);
      }
      connection.close();
    } catch (SQLException e) {
      ExceptionTracker.reportException(e);
      e.printStackTrace();
    }
    return stops;
  }

  private static final long THIRTY_MINUTES = 30*60*1000;
  private static final long THREE_MINUTES = 3*60*1000;
  private HashMap<TrafficType, ArrayList<String>> cachedMarkerMap = new HashMap<TrafficType, ArrayList<String>>();
  private long lastCacheTime;
  public synchronized HashMap<TrafficType, ArrayList<String>> getDeviationMarkerMap() {
    if ((Clock.currentTimeMillis() -  lastCacheTime) >  THREE_MINUTES) {
      cachedMarkerMap = createNewMarkerMap();
      lastCacheTime = Clock.currentTimeMillis();
    }
    return cachedMarkerMap;
  }

  private HashMap<TrafficType, ArrayList<String>> createNewMarkerMap() {
    HashMap<TrafficType, ArrayList<String>> markerMap = new HashMap<TrafficType, ArrayList<String>>();
    markerMap.put(TrafficType.BUS, createNewMarkerMap(TrafficType.BUS));
    markerMap.put(TrafficType.TRAIN, createNewMarkerMap(TrafficType.TRAIN));
    markerMap.put(TrafficType.TRAM, createNewMarkerMap(TrafficType.TRAM));
    return markerMap;
  }

  private ArrayList<String> createNewMarkerMap(TrafficType type) {
    ArrayList<String> stops = new ArrayList<String>();
    try {
      Connection connection = SQLWrapper.getConnection();
      String sql = "SELECT sid,avg(absdiff),max(ts) FROM sl.statistics where trafficType = " + type.mask + " AND ts > " + (Clock.currentTimeMillis() - THIRTY_MINUTES)+ " group by sid;";
      ResultSet rs = connection.createStatement().executeQuery(sql);
        while (rs.next()) {
          PositionMapping mapping = getAndVerifyMapping(rs.getLong("sid"));
          if (mapping != null) {
            Map<String, String> asMap = mapping.toMap();
            asMap.put("deviation", String.valueOf(rs.getDouble(2)));
            asMap.put("timestamp", String.valueOf(rs.getDouble(3)));
            stops.add(new Gson().toJson(asMap)); 
          }
        }
      connection.close();
    } catch (SQLException e) {
      ExceptionTracker.reportException(e);
      e.printStackTrace();
    }
    return stops;
  }

  /*
  public static PositionMapping getByName(double lat, double lng) {
    ArrayList<PositionMapping> list = PositionQuery.findByCoordinates(lat, lng, 0.0f);
    list = PosCalc.sortToNearest(lat, lng, list, 0.0f, false);
    if( list.size() > 0)
      return list.get(0);
    else
      return null;
  }*/


  private ArrayList<PositionMapping> findByBoxQuery(Box[] boxes, boolean small) {
    try {
      Connection connection = SQLWrapper.getConnection();
      PreparedStatement q = null;
      if (small)
        q = connection.prepareStatement(SMALL_BOX_QUERY);
      else
        q = connection.prepareStatement(LARGE_BOX_QUERY);

      ArrayList<PositionMapping> pos = new ArrayList<PositionMapping>();
      ResultSet rs = null;
      for (int i =0; i<4; i++) {
        q.setString(i+1, boxes[i].toString());
      }
      rs = q.executeQuery();
      if (rs != null && rs.next()) { 
        do {
          pos.add(cacheInstance.getMapping(rs.getLong("sid")));
        } while(rs.next());
      }
      connection.close();
      return pos;
    } catch (SQLException e) {
      ExceptionTracker.reportException(e);
      throw new RuntimeException(e);
    }
  }

  public PositionMapping getByName(String name) {
    Long sid = cacheInstance.getSidForName(name);
    if (sid == null) {
      @SuppressWarnings("deprecation")
      PositionMapping m = new PositionMapping(name, false);
      if (m.isInitialized()) {
        cacheInstance.put(m.getSid(), m);
      } else {
        return null;
      }
      return m;
    } else {
      return getAndVerifyMapping(sid);
    }
  }

  public ArrayList<PositionMapping> findByBox(double lat, double lng,
                                                     boolean small) {
    String key = new Box(lat, lng, small).toKey();
    ArrayList<PositionMapping> m = null;
    if (m == null) {
      Box[] boxes = null;
      if (small)
        boxes = PosCalc.getSmallBoxes(""+lat, ""+lng);
      else
        boxes = PosCalc.getLargeBoxes(""+lat, ""+lng);

      m = findByBoxQuery(boxes, small);
      cacheInstance.putBoxSearch(key, m, Clock.currentTimeMillis() + PositionCache.BOX_CACHE_TIMEOUT);
    }
    return m;
  }

  public ArrayList<PositionMapping> findByCoordinates(double lat, double lng, float acc) {
    ArrayList<PositionMapping> m = null;
    Debug.printFormat(PositionQuery.class, "Find by coordinateds: %s %s with accuracy %s", lat, lng, acc);

    // TODO: Pontentially search larger area if accuracy is low?
    // if (acc < Box.SMALL_EAST_WEST) { //FIXME
    //  m = findByBox(lat,lng,true); 
    // }
    if( m == null || m.size() == 0) {
      m =  findByBox(lat,lng,false);
    }
    return m;
  }
}
