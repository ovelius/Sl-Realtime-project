package se.locutus.db;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;

import se.locutus.util.Debug;
import se.locutus.util.Distance;

public class PositionMapping {

  private long sid;
  private String name;
  private String specificName;
  private double lng;
  private double lat;
  private String smallbox;
  private String largebox;
  private int trafficTypes;

  public static PreparedStatement departures() {
    return SQLWrapper.createPreparedStatement("SELECT * FROM departures WHERE sid = ?");
  }

  public static PreparedStatement smallBoxSearch() {
    return SQLWrapper.createPreparedStatement("SELECT * FROM position WHERE smallbox = ? OR smallbox = ? OR smallbox = ? OR smallbox = ?");
  }

  public static PreparedStatement largeBoxSearch() {
    return SQLWrapper.createPreparedStatement("SELECT * FROM position WHERE largebox = ? OR largebox = ? OR largebox = ? OR largebox = ?");
  }

  public static PreparedStatement prep() {
    return SQLWrapper.createPreparedStatement("SELECT * FROM position WHERE sid = ?");
  }

  public static PreparedStatement prepName() {
    return SQLWrapper.createPreparedStatement("SELECT * FROM position WHERE name = ?");
  }

  public static PreparedStatement prepNameLike() {
    return SQLWrapper.createPreparedStatement("SELECT * FROM position WHERE name like ?");
  }

  public static PreparedStatement insert() {
    return SQLWrapper.createPreparedStatement("INSERT INTO `position` (sid,name,specificName,lng,lat,smallbox,largebox,trafficTypes) VALUES (?,?,?,?,? ,?,?,?) ON DUPLICATE KEY UPDATE "+
     "sid = VALUES(sid), name = VALUES(name), specificName= VALUES(specificName), lng= VALUES(lng), lat = VALUES(lat), largebox = VALUES(largebox), smallbox=VALUES(smallbox), trafficTypes=VALUES(trafficTypes);");
  }


  @Override
  public boolean equals(Object obj) {
    if( obj instanceof PositionMapping ) {
      return ((PositionMapping)obj).sid == this.sid;
    }
    return false;
  }

  public float getRealDistance(double lat, double lng) {
    return Distance.getDistance(this.lat, this.lng, lat, lng);
  }

  public static ArrayList<PositionMapping> findByBoxQuery(Box[] boxes, boolean small) {
    PreparedStatement q = null;

    if( small )
      q = smallBoxSearch();
    else
      q = largeBoxSearch();

    try {
      ArrayList<PositionMapping> pos = new ArrayList<PositionMapping>();
      ResultSet rs = null;


        for( int i =0; i<4; i++)
          q.setString(i+1, boxes[i].toString());

        Debug.print(PositionMapping.class,"Executing:"+q.toString());
        rs = q.executeQuery();


      if( rs != null && rs.next()) { 
        do{
          pos.add(new PositionMapping(rs));

        } while(rs.next());
      } 
      return pos;

    } catch (SQLException e) {
      e.printStackTrace();
      return null;
    }

  }

  public int getTrafficTypes() {
    return trafficTypes;
  }

  public PositionMapping(ResultSet rs) throws SQLException {
    this.sid = rs.getLong("sid");
    this.name = rs.getString("name");
    this.specificName = rs.getString("specificName");
    this.lat = rs.getDouble("lat");
    this.lng = rs.getDouble("lng");
    this.smallbox = rs.getString("smallbox");
    this.largebox = rs.getString("largebox");
    this.trafficTypes = rs.getInt("trafficTypes");
  }

  public  ArrayList<String> getDepartures() {
    ArrayList<String>  dep = new ArrayList<String>();

    try {
      PreparedStatement departures = departures();
      departures.setLong(1, sid);
      ResultSet rs = departures.executeQuery();
      while( rs.next()){
        String name =rs.getString("name"); 
        checkTrains(name);
        dep.add(name);
      }
    } catch (SQLException e) {
      e.printStackTrace();
    }
    return dep;
  }

  public static int TRAFFICTYPE_METRO = 0x2;
  public static int TRAFFICTYPE_PENDEL = 0x4;
  public static int TRAFFICTYPE_LOKALBANA = 0x8;

  public static String[] PENDEL = {"'34 ", "'35 ", "'36 ","'37 ", "'38 "};
  public static String[] LOKALBANA = {"'22 ","'27 ","'28 ","'29 "};

  public void checkTrains(String name) {
    if (name.charAt(1) == PENDEL[0].charAt(1) &&
        !confirmedHasTrafficType(TRAFFICTYPE_PENDEL)){

      for (int i = 0; i<PENDEL.length; i++) {
        if (name.startsWith(PENDEL[i])) {
          setTrafficType(TRAFFICTYPE_PENDEL);
          break;
        }
      }
    } else if(name.charAt(1) == LOKALBANA[0].charAt(1) &&
              confirmedHasTrafficType(TRAFFICTYPE_LOKALBANA)) {
      for( int i = 0; i<LOKALBANA.length; i++) {
        if( name.startsWith(LOKALBANA[i])){

        setTrafficType(TRAFFICTYPE_LOKALBANA);

        break;
        }
      }
    }

  }

  public void storeDepartures(Collection<String> list) {
    for(String dep : list) {
      try{
        dep = dep.replace("'", "\\'");
        Statement st = SQLWrapper.createStatement();
        String sql = "INSERT INTO departures (sid,name) VALUES("+sid+", '"+dep+"');";
        st.executeUpdate(sql);

      } catch(Exception e){
      }
    }
  }

  public boolean isTrafficSet() {
    return this.trafficTypes != 0;
  }

  public boolean hasMetro() {
    if (this.trafficTypes == 0)
      return true;

    return (this.trafficTypes & 3) == 3;
  }

  public boolean confirmedHasTrafficType(int type) {
    return (this.trafficTypes & type) == type;
  }

  public void setTrafficType(int type) {
    try{
      Statement st = SQLWrapper.createStatement();
      String sql = null;

      this.trafficTypes = type | this.trafficTypes;
      sql = "UPDATE position SET trafficTypes = "+this.trafficTypes+" WHERE sid="+this.sid;
      st.executeUpdate(sql);
    } catch(Exception e){
      e.printStackTrace();
    }
  }

  public static void createTable() {
    Statement st = SQLWrapper.createStatement();
    try {
      st.executeUpdate("CREATE TABLE IF NOT EXISTS `position` (`sid` INT NOT NULL ,PRIMARY KEY(sid),"+
           "name VARCHAR(50) NOT NULL," +
           "specificName VARCHAR(100) NOT NULL," +
           "lng DOUBLE NOT NULL," +
           "lat DOUBLE NOT NULL,"+
           "smallbox VARCHAR(100) NOT NULL,"+
           "largebox VARCHAR(100) NOT NULL, trafficTypes INT NULL DEFAULT 0 "+
           ")");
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

  public void setSid(long sid) {
    this.sid = sid;
  }

  public String getName() {
    return name;
  }

  public void setName(String name) {
    this.name = name;
  }

  public String getSpecificName() {
    return specificName;
  }

  public void setSpecificName(String specificName) {
    this.specificName = specificName;
  }

  public double getLng() {
    return lng;
  }

  public void setLng(double lng) {
    this.lng = lng;
  }

  public double getLat() {
    return lat;
  }

  public void setLat(double lat) {
    this.lat = lat;
  }


  public String getSmallbox() {
    return smallbox;
  }


  public void setSmallbox(String smallbox) {
    this.smallbox = smallbox;
  }


  public String getLargebox() {
    return largebox;
  }


  public void setLargebox(String largebox) {
    this.largebox = largebox;
  }


  public boolean save() {
    try {
      PreparedStatement insert = insert();

      insert.setLong(1, sid);
      insert.setString(2, name);
      insert.setString(3, specificName);
      insert.setDouble(4, lng);
      insert.setDouble(5, lat);
      insert.setString(6, smallbox);
      insert.setString(7, largebox);
      insert.setInt(8, trafficTypes);

      return insert.executeUpdate() == 1;
    } catch (SQLException e) {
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

  public static void addToMap(Map<String,Object> map, String name, double lat, double lng) {
    map.put("lng", lng);
    map.put("lat", lat);
    ArrayList<String> names = new ArrayList<String>();
    names.add("'"+name+"'"); names.add("'"+name+"'");
    map.put("nameSplit",names);
  }

  public void addToMap(Map<String,Object> map) {
    map.put("lng", lng);
    map.put("lat", lat);
    ArrayList<String> names = new ArrayList<String>();
    names.add("'"+name+"'");
    names.add("'"+specificName+"'");
    map.put("nameSplit", names);
  }

  public PositionMapping(long sid, Map<String,Object> map) {
    setSid(sid);
    String lats = (String)map.get("ycoord");
    String lngs = (String)map.get("xcoord");
    lats = lats.substring(0,2)+"."+lats.substring(2,lats.length());
    lngs = lngs.substring(0,2)+"."+lngs.substring(2,lngs.length());
    setLat(Double.parseDouble(lats));
    setLng(Double.parseDouble(lngs));
    String name = (String)map.get("value");
    setSpecificName( name);
    if( name.contains("(")) 
      name = name.substring( 0, name.lastIndexOf("(")-1);
    setName(name);

    Box box = new Box(lats, lngs, false);
    setLargebox(box.toString());
    box = new Box(lats, lngs, true);
    setSmallbox(box.toString());
  }

  public PositionMapping(String name, boolean like) {
    try {
      this.sid = -1;

      PreparedStatement prep = null;
      if( like )
        prep = prepNameLike();
      else
        prep = prepName();


      ResultSet rs = null;

        prep.setString(1, name);
        rs = prep.executeQuery();

        if( rs!= null && rs.next()) {
          this.name = rs.getString("name");
          specificName = rs.getString("specificName");
          lng = rs.getDouble("lng");
          lat = rs.getDouble("lat");
          smallbox = rs.getString("smallbox");
          largebox = rs.getString("largebox");
          trafficTypes = rs.getInt("trafficTypes");
          this.sid = rs.getLong("sid");
          Debug.print(PositionMapping.class,"Found!"+rs.getLong("sid"));
        }
    } catch (SQLException e) {
      e.printStackTrace();
    }
  }

  public PositionMapping(long sid, String name,
      double lng, double lat, int trafficTypes) {
    super();
    this.sid = sid;
    this.name = name;
    this.specificName = name;
    this.lng = lng;
    this.lat = lat;
    this.trafficTypes = trafficTypes;
    PositionCache.mockPositionMapping(this);
  }

  public PositionMapping(long sid) {
    try {
      this.sid = -1;
      PreparedStatement prep = prep();
      ResultSet rs = null;

        prep.setLong(1, sid);
        rs = prep.executeQuery();

        if (rs!= null && rs.next()) {
          name = rs.getString("name");
          specificName = rs.getString("specificName");
          lng = rs.getDouble("lng");
          lat = rs.getDouble("lat");
          smallbox = rs.getString("smallbox");
          largebox = rs.getString("largebox");
          trafficTypes = rs.getInt("trafficTypes");
          this.sid = sid;
        }
    } catch (SQLException e) {
      e.printStackTrace();
    }
  }

  @Override
  public String toString() {
    return this.specificName+"("+sid+")";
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
}
