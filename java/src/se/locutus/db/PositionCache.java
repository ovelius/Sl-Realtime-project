package se.locutus.db;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

import javax.servlet.http.HttpServletRequest;

import com.google.gson.Gson;

import se.locutus.Autocomplete;
import se.locutus.connection.RPCStat;
import se.locutus.db.TrafficTypes.TrafficType;
import se.locutus.util.Debug;
import se.locutus.util.ExceptionTracker;

public class PositionCache implements RPCStat {

  private Autocomplete source = new Autocomplete();
  private HashMap<Long,PositionMapping> cache = new HashMap<Long, PositionMapping>();
  private HashMap<String,Long> sidMapping = new HashMap<String,Long>();

  private HashMap<String,ArrayList<PositionMapping>> boxCache = new HashMap<String,ArrayList<PositionMapping>>();
  private HashMap<String,Long> boxCacheTimeLong = new HashMap<String,Long>();

  public static final int BOX_CACHE_TIMEOUT = 120*60*1000;

  public static synchronized void initCache() {
    if( instance == null) {
      instance = new PositionCache();
    }
  }

  public static void clear() {
    instance = new PositionCache();
  }

  public PositionCache() {
    PositionMapping.createTable();
    Debug.addStat(this);
  }

  @Override
  public void getStatistics(Map<String, String> map,
      HttpServletRequest request, boolean write) {
    map.put("CachedPositions", ""+instance.cache.size());
    map.put("CachedLocationLookups", ""+instance.boxCache.size());
    map.put("_cmdClear", "SetMeToClear");
    if( write && request.getParameter("Clear") != null) {
      lowMemory();
    }
  }


  public static void lowMemory() {
    if( instance != null) {
      instance = new PositionCache();
    }
    System.gc();
    Debug.print(PositionCache.class,"Warning:Low memory");
  }

  private static PositionCache instance;
  private static boolean enabled = true;

  public static void mockPositionMapping(PositionMapping m) {
    if (instance == null) {
      initCache();
    }
    instance.cache.put(m.getSid(), m);
  }
  public static void disable() {
    enabled = false;
  }

  public static PositionMapping getAndVerifyMapping(long sid) {
    return enabled ? getAndVerifyMapping(sid, null) : null;
  }

  public static PositionMapping getAndVerifyMapping(long sid, Map<String,Object> map) {
    if( instance == null) {
      instance = new PositionCache();
    }
    return instance.getMapping(sid, map);
  }

  public boolean hasExpired(String key) {

    Long t = boxCacheTimeLong.get(key);
    return t == null || t < System.currentTimeMillis();
  }

  public static ArrayList<PositionMapping> searchStopsByName(String search, int limit) {
    ArrayList<PositionMapping> stops = new ArrayList<PositionMapping>();
    String sql =
        "SELECT * FROM position WHERE specificName like ? LIMIT " + limit;

    try {
      Connection connection = SQLWrapper.getConnection();
      PreparedStatement st = connection.prepareStatement(sql);
      st.setString(1, search + "%");
      ResultSet rs = st.executeQuery();
      while (rs.next()) {
        PositionMapping mapping = new PositionMapping(rs);
        stops.add(mapping);
      }
      connection.close();
    } catch (SQLException e) {
      ExceptionTracker.reportException(e);
      e.printStackTrace();
    }
    return stops;
  }

  public static ArrayList<PositionMapping> searchStopsForDeparture(String search, int limit) {
    ArrayList<PositionMapping> stops = new ArrayList<PositionMapping>();
    String sql =
        "SELECT p.* FROM position p JOIN departures d ON p.sid = d.sid WHERE d.name like ? LIMIT " + limit;
    try {
      Connection connection = SQLWrapper.getConnection();
      PreparedStatement st = connection.prepareStatement(sql);
      st.setString(1, "'" + search + "%");
      ResultSet rs = st.executeQuery();
      while (rs.next()) {
        PositionMapping mapping = new PositionMapping(rs);
        stops.add(mapping);
      }
      connection.close();
    } catch (SQLException e) {
      ExceptionTracker.reportException(e);
      e.printStackTrace();
    }
    return stops;
  }

  public static ArrayList<String> getAllStops(int limit, String search) {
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
  private static HashMap<TrafficType, ArrayList<String>> cachedMarkerMap = new HashMap<TrafficType, ArrayList<String>>();
  private static long lastCacheTime;
  public static synchronized HashMap<TrafficType, ArrayList<String>> getDeviationMarkerMap() {
    if ((System.currentTimeMillis() -  lastCacheTime) >  THREE_MINUTES) {
      cachedMarkerMap = createNewMarkerMap();
      lastCacheTime = System.currentTimeMillis();
    }
    return cachedMarkerMap;
  }

  private static HashMap<TrafficType, ArrayList<String>> createNewMarkerMap() {
    HashMap<TrafficType, ArrayList<String>> markerMap = new HashMap<TrafficType, ArrayList<String>>();
    markerMap.put(TrafficType.BUS, createNewMarkerMap(TrafficType.BUS));
    markerMap.put(TrafficType.TRAIN, createNewMarkerMap(TrafficType.TRAIN));
    markerMap.put(TrafficType.TRAM, createNewMarkerMap(TrafficType.TRAM));
    return markerMap;
  }

  private static ArrayList<String> createNewMarkerMap(TrafficType type) {
    ArrayList<String> stops = new ArrayList<String>();
    try {
      Connection connection = SQLWrapper.getConnection();
      String sql = "SELECT sid,avg(absdiff),max(ts) FROM sl.statistics where trafficType = " + type.mask + " AND ts > " + (System.currentTimeMillis() - THIRTY_MINUTES)+ " group by sid;";
      ResultSet rs = connection.createStatement().executeQuery(sql);
        while (rs.next()) {
          PositionMapping mapping = PositionCache.getAndVerifyMapping(rs.getLong("sid"));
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

  public static PositionMapping getByName(double lat, double lng) {
    ArrayList<PositionMapping> list = PositionCache.findByCoordinates(lat, lng, 0.0f);
    list = PosCalc.sortToNearest(lat, lng, list, 0.0f, false);
    if( list.size() > 0)
      return list.get(0);
    else
      return null;
  }

  public static PositionMapping getByName(String name) {
    if( instance == null) {
      instance = new PositionCache();
    }
    Long sid = instance.sidMapping.get(name);


    if( sid == null) {
      PositionMapping m = new PositionMapping(name, false);
      //Debug.print("name:"+m.toString()+" init:"+m.isInitialized());
      if( m.isInitialized()) {
        instance.cache.put(m.getSid(), m);
        instance.sidMapping.put(name, m.getSid());
      } else {
        if(  name.contains("(")) {
          name = name.substring(0, name.indexOf("(")).trim();
          m = new PositionMapping(name,true);
        }
        if(  m.isInitialized()) {
          instance.cache.put(m.getSid(), m);
          instance.sidMapping.put(name, m.getSid());
          return m;
          }
        else
          return null;
      }
      return m;
    } else {
      return getAndVerifyMapping(sid);
    }
  }

  public static ArrayList<PositionMapping> findByBox(double lat, double lng,
                                                     boolean small) {
    String key = new Box(lat, lng, small).toKey();
    ArrayList<PositionMapping> m = null;

    if( m == null) {
      Box[] boxes = null;
      if( small)
        boxes = PosCalc.getSmallBoxes(""+lat, ""+lng);
      else
        boxes = PosCalc.getLargeBoxes(""+lat, ""+lng);

      m = PositionMapping.findByBoxQuery( boxes, small);
      instance.boxCache.put(key, m); 
      instance.boxCacheTimeLong.put(key, System.currentTimeMillis()+(BOX_CACHE_TIMEOUT));
    }

    return m;
  }


  public static ArrayList<PositionMapping> findByCoordinates(double lat, double lng, float acc) {
    return findByCoordinates(lat, lng, acc, 0.0f);
  }

  public static ArrayList<PositionMapping> findByCoordinates(double lat, double lng, float acc, float maxD) {
    if( instance == null) {
      instance = new PositionCache();
    }
    ArrayList<PositionMapping> m = null;
    Debug.print(PositionCache.class,"find by coordinateds:"+lat+" "+lng+" with accuracy "+acc);

    //if( acc < Box.SMALL_EAST_WEST) { //FIXME
  //    m = findByBox(lat,lng,true); 
    //}
    if( m == null || m.size() == 0) {
      m =  findByBox(lat,lng,false);
    }

    return m;
  }

  public PositionMapping getMapping(long sid) {
    return getMapping( sid, null);
  }

  public PositionMapping getMapping(long sid, Map<String,Object> map) {
    PositionMapping m = cache.get(sid);
    if (m == null) {
      m = new PositionMapping(sid);
      if (!m.isInitialized()) {
        if (map == null) {
          map = source.getData(sid);
        }
        m = new PositionMapping(sid, map);
        m.save();
      }

      cache.put(sid, m);
      sidMapping.put(m.getName(), sid);
    }
    return m;
  }

  public static void main3(String[] args) {
    Debug.enable();
    for (PositionMapping m :  searchStopsByName("Ki", 10)) {
      System.out.println(m.toString());
    }
  }

  public static void main(String[] args) {
    Debug.enable();
    for (PositionMapping m : searchStopsForDeparture("172", 10)) {
      System.out.println(m.toString());
    }
  }

  /**
   * @param args
   */
  public static void main2(String[] args) { /*
    Statement st = SQLWrapper.createStatement();
   // Autocomplete source = new Autocomplete();
    try {
      ResultSet rs = st.executeQuery("SELECT * FROM position LIMIT 20000");
      int i = 0;

      while( rs.next()) {
        System.out.println("Count:"+i);
        i++;
        PositionMapping m = new PositionMapping(rs);
        m.setTrafficTypeWriteThrough(0, false);
       System.out.println("Reset traffic type for "+m);
       }

    } catch (SQLException e) {
      e.printStackTrace();
      // TODO Auto-generated catch block
    } */
  }

  public static void enable() {
    enabled = true;
  }

}
