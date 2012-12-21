package se.locutus.db;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

import javax.servlet.http.HttpServletRequest;

import se.locutus.Autocomplete;
import se.locutus.connection.RPCStat;
import se.locutus.util.Debug;

public class PositionCache implements RPCStat {


  private Autocomplete source = new Autocomplete();
  private HashMap<Long,PositionMapping> cache = new HashMap<Long, PositionMapping>();
  private HashMap<String,Long> sidMapping = new HashMap<String,Long>();

  private HashMap<String,ArrayList<PositionMapping>> boxCache = new HashMap<String,ArrayList<PositionMapping>>();
  private HashMap<String,Long> boxCacheTimeLong = new HashMap<String,Long>();

  private HashMap<String,Long> boxPopularityTimeLong = new HashMap<String,Long>();
  private HashMap<String,Integer> boxPopularity = new HashMap<String,Integer>();

  public static final int BOX_CACHE_TIMEOUT = 120*60*1000;


  public static synchronized void initCache() {
    if( instance == null) {
      instance = new PositionCache();
    }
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

  public static PositionMapping getAndVerifyMapping(long sid) {
    return getAndVerifyMapping(sid, null);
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

  private synchronized static void increasePopularity(String key) {

    if( instance == null) initCache();

    long time = System.currentTimeMillis();
    long t = instance.boxPopularityTimeLong.containsKey(key) ? instance.boxPopularityTimeLong.get(key) : 0;

    if( t < time) {
      instance.boxPopularity.put(key, 1);
      instance.boxPopularityTimeLong.put(key, time+(BOX_CACHE_TIMEOUT));
    } else {
      int p = instance.boxPopularity.containsKey(key) ? instance.boxPopularity.get(key) :0;
      instance.boxPopularity.put(key, p+1);
    }
  }

  public static void boxPopularity(double lat, double lng) {
    if( instance == null) {
      instance = new PositionCache();
    }
    Debug.print(PositionCache.class,"Increasing popularity of area "+lat+" "+lng);
    String key = new Box(lat, lng, true).toKey();
    String key2 = new Box(lat, lng, false).toKey();

    increasePopularity(key); increasePopularity(key2);
  }

  public static ArrayList<String> getAllStops(int limit, String search) {
    ArrayList<String> stops = new ArrayList<String>();
    Statement st = SQLWrapper.createStatement();

    String sql = "SELECT * FROM sl.position LIMIT "+limit+";";

    if( search != null) {
      search = search.replaceAll("'", "\\'");
      sql  = "SELECT * FROM sl.position WHERE specificName like '"+search+"%'";
    }

    ResultSet rs;
    try {
      rs = st.executeQuery(sql);
    while (rs.next()) {
       String q = "new google.maps.Marker({ map: map,"+
              "position: new google.maps.LatLng("+rs.getDouble("lat")+", "+rs.getDouble("lng")+"),"+
              "title: '"+rs.getString("name")+"'});";
       stops.add(q);
    }
    } catch (SQLException e) {
      // TODO Auto-generated catch block
      e.printStackTrace();
    }

    return stops;
  }



  public static ArrayList<String> getPopularity() {
    if( instance == null) {
      instance = new PositionCache();
    }
    double max = 0;
    ArrayList<String> script = new ArrayList<String>();
    for( String key : instance.boxPopularity.keySet()) {
      int p =instance.boxPopularity.get(key);
      max = Math.max(p, max);
    }

    long time = System.currentTimeMillis();
    Iterator<String> it = instance.boxPopularity.keySet().iterator();
    while( it.hasNext()) {
      String key = it.next();
      long t = instance.boxPopularityTimeLong.get(key);
      if( t > time) {
        double d = instance.boxPopularity.get(key);
        String v = Box.fromKeyToJavaScript(key,  Math.max( (d/max)*0.85, 0.1));
        script.add(v);
      } else {
        instance.boxPopularityTimeLong.remove(key);
        it.remove();
        Debug.print(PositionCache.class,"Removing old box:"+key);
      }
    }

    return script;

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

  public static ArrayList<PositionMapping> findByBox(double lat, double lng, boolean small) {
    String key = new Box(lat, lng, small).toKey();
    ArrayList<PositionMapping> m = null;

    PositionCache.increasePopularity(key);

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
    //use maxD FIXME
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
  public PositionMapping getMapping(long sid,Map<String,Object> map) {
    PositionMapping m = cache.get(sid);

    if( m == null) {
      m = new PositionMapping(sid);

      if( !m.isInitialized()) {
        if( map == null)
          map = source.getData(sid);
        m = new PositionMapping(sid,map);
        m.save();
      }

      cache.put(sid, m);
      sidMapping.put(m.getName(), sid);
    }

    return m;
  }
  /**
   * @param args
   */
  public static void main(String[] args) {
    Statement st = SQLWrapper.createStatement();
    Autocomplete source = new Autocomplete();
    try {
      ResultSet rs = st.executeQuery("SELECT * FROM position LIMIT 20000");
      int i = 0;

      while( rs.next()) {
        System.out.println("Count:"+i);
        i++;
        PositionMapping m = new PositionMapping(rs);
        //String n = m.getSpecificName();

          Map<String,Object> data = source.getData(m.getSid());

          PositionMapping ne = new PositionMapping(m.getSid(),data);



          if( !m.toString().equals(ne.toString() )) {
            System.out.println("replacing "+m+" with "+ne);
            ne.save();
          }

          Thread.sleep(400);

          //return ;
        }

    } catch (SQLException e) {
      // TODO Auto-generated catch block
      e.printStackTrace();
    } catch (InterruptedException e) {
      // TODO Auto-generated catch block
      e.printStackTrace();
    }
  }



}
