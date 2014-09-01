package se.locutus.db;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;

import se.locutus.util.Debug;
import se.locutus.util.ExceptionTracker;

import com.google.inject.Inject;
import com.google.inject.Provider;
import com.google.inject.Singleton;

@Singleton
public class PositionQuery {
  private static String SMALL_BOX_QUERY = "SELECT sid FROM position WHERE smallbox = ? OR smallbox = ? OR smallbox = ? OR smallbox = ?";
  private static String LARGE_BOX_QUERY = "SELECT sid FROM position WHERE largebox = ? OR largebox = ? OR largebox = ? OR largebox = ?";
  private final PositionCache cacheInstance;
  private final Provider<Connection> connectionProvider;

  @Inject
  public PositionQuery(
      PositionCache positionCache,
      Provider<Connection> connectionProvider) {
    this.cacheInstance = positionCache;
    this.connectionProvider = connectionProvider;
  }

  @Deprecated // use AutoComplete instead.
  public PositionMapping getAndVerifyMapping(long sid) {
   return cacheInstance.getMapping(sid, null);
  }

  public boolean stopIsLoaded(long sid) {
    return cacheInstance.isLoadedInCache(sid);
  }

  public ArrayList<PositionMapping> searchStopsByName(String search, int limit) {
    ArrayList<PositionMapping> stops = new ArrayList<PositionMapping>();
    String sql =
        "SELECT sid FROM position WHERE specificName like ? LIMIT " + limit;

    try {
      Connection connection = connectionProvider.get();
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
      Connection connection = connectionProvider.get();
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
      Connection connection = connectionProvider.get();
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

  private ArrayList<PositionMapping> findByBoxQuery(Box[] boxes, boolean small) {
    try {
      Connection connection = connectionProvider.get();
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
      cacheInstance.putBoxSearch(key, m);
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

  public PositionCache getCacheInstance() {
    return cacheInstance;
  }
}
