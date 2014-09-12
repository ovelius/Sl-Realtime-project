package se.locutus.db;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

import se.locutus.PositionMappingProvider;
import se.locutus.db.TrafficTypes.TrafficType;
import se.locutus.util.Clock;
import se.locutus.util.ExceptionTracker;

import com.google.gson.Gson;
import com.google.inject.Inject;
import com.google.inject.Provider;
import com.google.inject.Singleton;

@Singleton
public class DeviationMarkerMap {
  @Inject
  private Provider<Connection> connectionProvider;
  @Inject
  private PositionMappingProvider positionMappingProvider;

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

  private ArrayList<String> createNewMarkerMap(TrafficType type) {
    ArrayList<String> stops = new ArrayList<String>();
    try {
      Connection connection = connectionProvider.get();
      String sql = "SELECT sid,avg(absdiff),max(ts) FROM sl.statistics where trafficType = " + type.mask + " AND ts > " + (Clock.currentTimeMillis() - THIRTY_MINUTES)+ " group by sid;";
      ResultSet rs = connection.createStatement().executeQuery(sql);
        while (rs.next()) {
          PositionMapping mapping = positionMappingProvider.getForSid((int) rs.getLong("sid"));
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

  private HashMap<TrafficType, ArrayList<String>> createNewMarkerMap() {
    HashMap<TrafficType, ArrayList<String>> markerMap = new HashMap<TrafficType, ArrayList<String>>();
    markerMap.put(TrafficType.BUS, createNewMarkerMap(TrafficType.BUS));
    markerMap.put(TrafficType.TRAIN, createNewMarkerMap(TrafficType.TRAIN));
    markerMap.put(TrafficType.TRAM, createNewMarkerMap(TrafficType.TRAM));
    return markerMap;
  }
}
