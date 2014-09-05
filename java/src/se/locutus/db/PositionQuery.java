package se.locutus.db;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;

import se.locutus.util.ExceptionTracker;
import se.poochoo.proto.Messages.SelectionDeviceData;

import com.google.inject.Inject;
import com.google.inject.Provider;
import com.google.inject.Singleton;

@Singleton
public class PositionQuery {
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
    search = search.replaceAll("'", "\\'");
    for (Long sid : cacheInstance.getSearchByName(search)) {
      stops.add(cacheInstance.getMapping(sid));
    }
    return stops;
  }

  public ArrayList<PositionMapping> searchStopsForDeparture(String search, int limit) {
    ArrayList<PositionMapping> stops = new ArrayList<PositionMapping>();
    search = search.replaceAll("'", "\\'");
    for (Long sid : cacheInstance.getSearchByDepartureName(search)) {
      stops.add(cacheInstance.getMapping(sid));
    }
    return stops;
  }


  public ArrayList<PositionMapping> findByCoordinates(double lat, double lng, float acc) {
    return findByCoordinates(SelectionDeviceData.Position.newBuilder()
        .setLat(lat)
        .setLng(lng)
        .setAccuracy((int)acc)
        .build());
  }

  public ArrayList<PositionMapping> findByCoordinates(SelectionDeviceData.Position position) {
    ArrayList<PositionMapping> stops = new ArrayList<PositionMapping>();
    for (Long sid : cacheInstance.getSearchByPostion(position)) {
      stops.add(cacheInstance.getMapping(sid));
    }
    return stops;
  }

  public PositionCache getCacheInstance() {
    return cacheInstance;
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
}
