package se.locutus.db;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import se.locutus.db.TrafficTypes.TrafficType;
import se.locutus.departuredata.DepartureData;
import se.locutus.departuredata.StopSearchData.SingleStopData;
import se.locutus.ng.NgAdapter;
import se.locutus.proto.Ng;
import se.locutus.util.Debug;
import se.locutus.util.Distance;
import se.locutus.util.ExceptionTracker;
import se.poochoo.Statistics;
import se.poochoo.function.Functions;

import com.google.common.base.Preconditions;
import com.google.common.collect.FluentIterable;
import com.google.common.collect.Sets;
import com.google.protobuf.InvalidProtocolBufferException;

public class PositionMapping {
  private static String DEPARTURES_NG = "SELECT * FROM departures_ng WHERE sid = ?";
  private static String DEPARTURE_COUNT = "SELECT COUNT(*) FROM departures_ng WHERE sid = ?";
  private static String DELETE_DEPARTURES = "DELETE FROM departures WHERE sid = ?";
  private static String CREATE = "SELECT * FROM position WHERE sid = ?";
  private static String CREATE_NAME = "SELECT * FROM position WHERE name = ?";
  private static String CREATE_NAME_LIKE = "SELECT * FROM position WHERE name like ?";
  private static String INSERT_TEST = "INSERT INTO position (sid,name,specificName,lng,lat,smallbox,largebox,trafficTypes) VALUES (?,?,?,?,? ,?,?,?);";
  private static String INSERT = "INSERT INTO position (sid,name,specificName,lng,lat,smallbox,largebox,trafficTypes) VALUES (?,?,?,?,? ,?,?,?) ON DUPLICATE KEY UPDATE "+
     "sid = VALUES(sid), name = VALUES(name), specificName= VALUES(specificName), lng= VALUES(lng), lat = VALUES(lat), largebox = VALUES(largebox), smallbox=VALUES(smallbox), trafficTypes=VALUES(trafficTypes);";
  private static String INSERT_NG_DEPARTURE = "INSERT INTO departures_ng (sid,canonical_name, departure_data) VALUES(?, ?, ?);";
   
  private long sid = -1;
  private String name;
  private String specificName;
  private double lng;
  private double lat;
  private String smallbox;
  private String largebox;
  private int trafficTypes;
  private int departureCount = -1;

  private Instant lastDepartureStoreTime = Instant.MIN;
  /**
   * Load a new PositionMapping from the DataBase. 
   */
  public PositionMapping(long sid) {
    PreparedStatement prep = null;
    try {
      Connection connection = SQLWrapper.PROVIDER.get();
      prep = connection.prepareStatement(CREATE);
      ResultSet rs = null;
      prep.setLong(1, sid);
      rs = prep.executeQuery();
      if (rs!= null && rs.next()) {
        setPropertiesFromResultSet(rs);
      }
      connection.close();
    } catch (SQLException e) {
      System.err.println("Failure macfailure!");
      ExceptionTracker.reportException(e);
      // e.printStackTrace();
      sid = -1;
      throw new RuntimeException(e);
    }
  }

  /**
   * Construct a PositionMapping from a JSON parsed map. 
   */
  public PositionMapping(SingleStopData data) {
    setPropertiesFrom(data);
  }

  private void setPropertiesFrom(SingleStopData data) {
    this.sid = data.getSiteId();
    this.lat = data.getLat();
    this.lng = data.getLng();
    String name = data.getName();
    this.specificName = name;
    if (name.contains("(")) 
      name = name.substring( 0, name.lastIndexOf("(")-1);
    this.name = name;
    try {
      setBoxFromPosition();
    } catch (StringIndexOutOfBoundsException e) {
      throw new IllegalStateException(
          String.format("Corrupt Position %s, lat %s lng %s ", sid, lat, lng), e);
    }
  }
  
  public void setBoxFromPosition() {
    Box box = new Box(lat, lng, false);
    this.largebox = box.toString();
    box = new Box(lat, lng, true);
    this.smallbox = box.toString();
  }

  public PositionMapping(ResultSet rs) throws SQLException {
    setPropertiesFromResultSet(rs);
  }

  @Deprecated
  public PositionMapping(String name, boolean like) {
    try {
      Connection connection = SQLWrapper.PROVIDER.get();
      this.sid = -1;
      PreparedStatement prep = null;
      if (like)
        prep = connection.prepareStatement(CREATE_NAME_LIKE);
      else
        prep = connection.prepareStatement(CREATE_NAME);

      ResultSet rs = null;
      prep.setString(1, name);
      rs = prep.executeQuery();

      if (rs!= null && rs.next()) {
        this.name = rs.getString("name");
        specificName = rs.getString("specificName");
        lng = rs.getDouble("lng");
        lat = rs.getDouble("lat");
        smallbox = rs.getString("smallbox");
        largebox = rs.getString("largebox");
        trafficTypes = rs.getInt("trafficTypes");
        this.sid = rs.getLong("sid");
        Debug.printFormat(PositionMapping.class, "Found! %s", rs.getLong("sid"));
      }
      connection.close();
    } catch (SQLException e) {
      ExceptionTracker.reportException(e);
      e.printStackTrace();
    }
  }

  public PositionMapping() {
    // TODO Auto-generated constructor stub
  }

  @Override
  public boolean equals(Object obj) {
    if (obj instanceof PositionMapping) {
      PositionMapping other = (PositionMapping)obj;
      if (other.sid == this.sid) {
        return true;
      }
      // Exactly the same coordinates.
      return other.lat == this.lat && this.lng == other.lng;
    }
    return false;
  }

  @Override
  public int hashCode() {
    return ((Double)lat).hashCode() ^ ((Double)lng).hashCode();
  }

  private void setPropertiesFromResultSet(ResultSet rs) throws SQLException {
    this.sid = rs.getLong("sid");
    this.name = rs.getString("name");
    this.specificName = rs.getString("specificName");
    this.lat = rs.getDouble("lat");
    this.lng = rs.getDouble("lng");
    this.smallbox = rs.getString("smallbox");
    this.largebox = rs.getString("largebox");
    this.trafficTypes = rs.getInt("trafficTypes");
  }

  public float getRealDistance(double lat, double lng) {
    return Distance.getDistance(this.lat, this.lng, lat, lng);
  }

  public int getTrafficTypes() {
    return trafficTypes;
  }

  public List<String> getDeparturesLegacy() {
    List<Ng.DepartureData> list = getDeparturesNg();
    departureCount = list.size();
    return FluentIterable.from(list)
        .transform(Functions.DEPARTURE_NG_DATA_STRING)
        .toList();
  }
  
  public List<Ng.DepartureData> getDeparturesNg() {
    ArrayList<Ng.DepartureData>  dep = new ArrayList<>();
    try {
      Connection connection = SQLWrapper.PROVIDER.get();
      PreparedStatement departures = connection.prepareStatement(DEPARTURES_NG);
      departures.setLong(1, sid);
      ResultSet rs = departures.executeQuery();
      while (rs.next()) {
        Ng.DepartureData data = Ng.DepartureData.parseFrom(rs.getBytes("departure_data")); 
        dep.add(data);
      }
      connection.close();
    } catch (SQLException | InvalidProtocolBufferException e) {
      ExceptionTracker.reportException(e);
      throw new RuntimeException(e);
    }
    return dep;
  }

  public boolean nameIsAllNumbers() {
    return name != null && name.length() > 1 && name.matches("[0-9]+");
  }

  public void storeDepartures(List<DepartureData> departureData, NgAdapter adapter, Instant now) {
    Set<Integer> existing = FluentIterable.from(this.getDeparturesNg())
        .transform(Functions.DEPARTURE_NG_DATA_HASH)
        .toSet();  
    Set<Ng.DepartureData> filteredDepartureData = Sets.newHashSet();
    
    for (DepartureData data : departureData) {
      if (!existing.contains(Functions.DEPARTURE_DATA_HASH.apply(data))) {
        filteredDepartureData.add(adapter.toProtoDepatureData(data));
      }
    }
    
    if (filteredDepartureData.size() < departureData.size()) {
      Statistics.report(getClass(), "dedupeDeparturesNotSaved", (departureData.size() - filteredDepartureData.size()));
    }
    Debug.printFormat(
        getClass(), 
        "Storing departures for %s departures: '%s'",
        sid, filteredDepartureData);
    lastDepartureStoreTime = now;
    storeNgDeparturesInternal(filteredDepartureData);
  }

  private void storeNgDeparturesInternal(Collection<Ng.DepartureData> departures) {
    Connection connection = null;
    try{
      connection = SQLWrapper.PROVIDER.get();
      if (connection != null) {
        for (Ng.DepartureData proto : departures) {
           PreparedStatement insert = connection.prepareStatement(INSERT_NG_DEPARTURE);
           insert.setLong(1, sid);
           insert.setString(2, proto.getCanonicalName());
           insert.setBytes(3, proto.toByteArray());
           try {
            insert.executeUpdate();
           } catch (SQLException e1) {
             ExceptionTracker.reportException(e1);
             Statistics.report(getClass(), "errorStoringNgDepartures");
           }
        }
      }
    } catch(Exception e) {
      ExceptionTracker.reportException(e);
    } finally {
      try {
        connection.close();
      } catch (SQLException e) {
        // TODO Auto-generated catch block
        e.printStackTrace();
      }
    }
  }
  
  public boolean hasTrafficType(TrafficType type) {
    return (trafficTypes & type.mask) == type.mask;
  }

  public void setTrafficTypeWriteThrough(TrafficType type) {
    setTrafficTypeWriteThrough(type.mask, true);
  }

  public void setTrafficTypeWriteThrough(int trafficTypes, boolean mask) {
    if (mask) {
      this.trafficTypes = trafficTypes | this.trafficTypes;
    } else {
      this.trafficTypes = trafficTypes;
    }
    if (SQLWrapper.isEnabled()) {
      try{
        Connection connection = SQLWrapper.PROVIDER.get();
        Statement st = connection.createStatement();
        String sql = null;
        sql = "UPDATE position SET trafficTypes = "+this.trafficTypes+" WHERE sid="+this.sid;
        st.executeUpdate(sql);
        connection.close();
      } catch(Exception e){
        ExceptionTracker.reportException(e);
        e.printStackTrace();
      }
    }
  }

  public static void createTable() {
    Connection connection = null;
    try {
      connection = SQLWrapper.PROVIDER.get();
      Statement st = connection.createStatement();
      st.executeUpdate("CREATE TABLE IF NOT EXISTS position (sid INT NOT NULL ,PRIMARY KEY(sid),"+
           "name VARCHAR(50) NOT NULL," +
           "specificName VARCHAR(100) NOT NULL," +
           "lng DOUBLE NOT NULL," +
           "lat DOUBLE NOT NULL,"+
           "smallbox VARCHAR(100) NOT NULL,"+
           "largebox VARCHAR(100) NOT NULL, trafficTypes INT NOT NULL"+
           ")");
      st.executeUpdate("CREATE TABLE IF NOT EXISTS departures_ng (" +
          "sid INT NOT NULL, canonical_name VARCHAR(100) NOT NULL, " + 
          "PRIMARY KEY(sid, canonical_name),"+
          "departure_data VARBINARY (10000) NOT NULL)");
      connection.close();
    } catch (SQLException e) {
      e.printStackTrace();
      ExceptionTracker.reportException(e);
      Debug.printFormat(PositionMapping.class, "Could not create PositionMapping table");
    }
    try {
      if (connection != null && !connection.isClosed()) {
        connection.close();
      }
    } catch (SQLException e) {
      e.printStackTrace();
    }
  }

  public boolean isInitialized() {
    return sid != -1;
  }

  public long getSid() {
    return sid;
  }

  public String getName() {
    return name;
  }

  public String getSpecificName() {
    return specificName;
  }

  public double getLng() {
    return lng;
  }

  public double getLat() {
    return lat;
  }

  public String getSmallbox() {
    return smallbox;
  }

  public String getLargebox() {
    return largebox;
  }

  public void deleteAllDepartures() {
    try {
      Connection connection = SQLWrapper.PROVIDER.get();
      PreparedStatement insert = connection.prepareStatement(DELETE_DEPARTURES);
      insert.setLong(1, sid);
      insert.executeUpdate();
      connection.close();
    } catch (SQLException e) {
      ExceptionTracker.reportException(e);
      e.printStackTrace();
    }
  }

  private void loadDepartureCount() {
    try {
      Connection connection = SQLWrapper.PROVIDER.get();
      PreparedStatement insert = connection.prepareStatement(DEPARTURE_COUNT);
      insert.setLong(1, sid);
      ResultSet rs = insert.executeQuery();
      if (rs.next()) {
        departureCount = rs.getInt(1);
      } else {
        departureCount = 0;
      }
      connection.close();
    } catch (SQLException e) {
      ExceptionTracker.reportException(e);
      e.printStackTrace();
    }
  }

  public void refresh() {
    try {
      Connection connection = SQLWrapper.PROVIDER.get();
      PreparedStatement prep = connection.prepareStatement(CREATE);
      ResultSet rs = null;
      prep.setLong(1, sid);
      rs = prep.executeQuery();
      if (rs!= null && rs.next()) {
        setPropertiesFromResultSet(rs);
      }
      connection.close();
    } catch (SQLException e) {
      ExceptionTracker.reportException(e);
      e.printStackTrace();
      sid = -1;
    }
  }

  public boolean save() {
    try {
      Connection connection = SQLWrapper.PROVIDER.get();
      PreparedStatement insert = connection.prepareStatement(SQLWrapper.isTest() ? INSERT_TEST : INSERT);
      insert.setLong(1, sid);
      insert.setString(2, name);
      insert.setString(3, specificName);
      insert.setDouble(4, lng);
      insert.setDouble(5, lat);
      insert.setString(6, smallbox);
      insert.setString(7, largebox);
      insert.setInt(8, trafficTypes);
      boolean result =  insert.executeUpdate() == 1;
      connection.close();
      return result;
    } catch (SQLException e) {
      ExceptionTracker.reportException(e);
      e.printStackTrace();
      return false;
    }
  }

  public String toIMGSRC() {
    Box b = new Box(""+lat, ""+lng, false);
    Box b2 = new Box(""+lat, ""+lng, true);
    return "http://maps.google.com/maps/api/staticmap?zoom=14&size=512x512&maptype=roadmap&markers=color:blue|label:A|"+b.lat1+","+b.lng1+"&markers=color:blue|label:B|"+b.lat2+","+b.lng2+"&markers=color:red|label:B|"+lat+","+lng+"&sensor=false\n" +
        "http://maps.google.com/maps/api/staticmap?zoom=14&size=512x512&maptype=roadmap&markers=color:yellow|label:A|"+b2.lat1+","+b2.lng1+"&markers=color:yellow|label:B|"+b2.lat2+","+b2.lng2+"&markers=color:red|label:B|"+lat+","+lng+"&sensor=false";
  }

  public void putTitle(Map<String,Object> map, PositionMapping dst, double lat, double lng) {
    int distanceToDst = (int)(Distance.getDistance(lat, lng, dst.getLat(), dst.getLng()));
    int distanceToDep = (int)(Distance.getDistance(lat, lng, this.lat, this.lng));
    map.put("infoText", this.name+"("+distanceToDep+"m)-" +dst.name+"("+distanceToDst+"m)");
  }

  public static void putTitle(String name,Map<String,Object> map, PositionMapping dst,double tLat, double tLng , double lat, double lng) {
    int distanceToDst = (int)(Distance.getDistance(lat, lng, dst.getLat(), dst.getLng()));
    int distanceToDep = (int)(Distance.getDistance(lat, lng, tLat, tLng));
    map.put("infoText", name+"("+distanceToDep+"m)-" +dst.name+"("+distanceToDst+"m)");
  }

  public void addToMap(Map<String,Object> map) {
    map.put("lng", lng);
    map.put("lat", lat);
    ArrayList<String> names = new ArrayList<String>();
    names.add("'"+name+"'");
    names.add("'"+specificName+"'");
    map.put("nameSplit", names);
  }


  public static PositionMapping createForTest(long sid, String name,
      double lng, double lat, int trafficTypes) {
    PositionMapping mapping = new PositionMapping();
    mapping.sid = sid;
    mapping.name = name;
    mapping.specificName = name;
    mapping.lng = lng;
    mapping.lat = lat;
    mapping.trafficTypes = trafficTypes;
    mapping.setBoxFromPosition();
    return mapping;
  }

  public Map<String, String> toMap() {
    HashMap<String, String> asMap = new HashMap<String, String>();
    asMap.put("lng", String.valueOf(lng));
    asMap.put("lat", String.valueOf(lat));
    asMap.put("name", name);
    asMap.put("specificName", specificName);
    asMap.put("sid", String.valueOf(sid));
    return asMap;
  }

  @Override
  public String toString() {
    return String.format(
        "%s %s %s %s", specificName, sid, lat, lng);
  }

  public int getDepartureCount() {
    if (departureCount < 0) {
      loadDepartureCount();
    }
    return departureCount;
  }

  public String getPosition() {
    return "lat:" + lat + "lng: " + lng;
  }

  public boolean compareAndVerifyWith(
      SingleStopData data) {
    Preconditions.checkArgument(
        data.getSiteId() == this.sid);
    if (data.getName().toUpperCase().equals(data.getName())) {
      return false;
    }
    boolean propertiesEqual = (specificName.equals(data.getName())
        && equal(lat, data.getLat())
        && equal(lng, data.getLng()));
    if (!propertiesEqual) {
      Debug.printFormat(getClass(), "PositionMapping needs update! \n Current: %s\n Data: %s", this, data);
      setPropertiesFrom(data);
      save();
      Statistics.report(getClass(), "UpdateFromSingleStopData");
    }
    return !propertiesEqual;
  }

  private boolean equal(double d1, double d2) {
    return Math.abs(d1 - d2) < 0.000001;
  }

  public Instant getLastDepartureStoreTime() {
    return lastDepartureStoreTime;
  }
}
