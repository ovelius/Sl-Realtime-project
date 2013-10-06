package se.locutus.util;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.text.DecimalFormat;
import java.util.Map;

import javax.servlet.http.HttpServletRequest;

import se.locutus.db.SQLWrapper;
import se.locutus.departuredata.Departure;

public class ViewDepartureStatistics {

  public static final long HOURS = 3*60*60*1000;
  private static final double STD95CONF = 1.96;
  private ResultSet rs;
  private Connection connection;
  
  private static DecimalFormat df = new DecimalFormat("#.##");
  private static String valToNiceS(double v, boolean autoFormat) {
    v /= 1000;
    if (autoFormat) {
      String s = " sek";
      if (Math.abs(v) > 120) {
        v /= 60;
        s = " min";
      }
      return df.format(v)+s;
    } else {
      return df.format(v);
    }
  }
  
  public void getAllRecords(Map<String,String> map) throws SQLException {
    while(rs.next()) {
      
    }
  }
  
  public void computeData(Map<String,String> map, boolean autoFormat) throws SQLException {
    long sum = 0;
    long max = Long.MIN_VALUE;
    long min = Long.MAX_VALUE;
    int n = 0;
    int dropped = 0;
    long lastRecord = 0;
    long firstRecord = Long.MAX_VALUE;
    
    String maxdep = "";
    String mindep = "";
    
    
    while(rs.next()) {
      long diff = rs.getLong("absdiff");
      if (diff > HOURS || diff < -HOURS) {
        dropped++; 
        continue;
      }
      n++;
      if(lastRecord<rs.getLong("ts")) {
        lastRecord = rs.getLong("ts");      
      }
      if(firstRecord>rs.getLong("ts")) {
        firstRecord = rs.getLong("ts");
      }
      if(diff<min) {
        min = diff;
        mindep = rs.getLong("sid")+" "+rs.getString("departureName");
      }
      if(diff>max) {
        max = diff;
        maxdep = rs.getLong("sid")+" "+rs.getString("departureName");
      }
      sum += diff;
    }
    
    if (n == 0) {
      map.put("", "No data matching your query");
      return;
    }
    map.put("MaxDep", maxdep);
    map.put("MinDep", mindep);
    map.put("Sum", valToNiceS(sum, autoFormat));
    map.put("DroppedRecords", String.valueOf(dropped));  
    
    Debug.print(getClass(), "Processed "+n+" records");
    long mean = sum/n;
  
    map.put("LastRecord", Departure.TIMESTAMP.format(lastRecord));
    map.put("FirstRecord", Departure.TIMESTAMP.format(firstRecord));
    map.put("Min", valToNiceS(min, autoFormat));
    map.put("Max", valToNiceS(max, autoFormat));
    map.put("Mean", valToNiceS(mean, autoFormat));
    
    if(rs.first()) {
      long meansum = 0;
      int records = 0;
      do {
         long diff = rs.getLong("absdiff");
         long meandiff = mean-diff;
         meansum += meandiff*meandiff;
         records++;
      } while(rs.next());
      Debug.print(getClass(), "Processed "+records+" for StdDev");
      map.put("Records", String.valueOf(n));
      meansum /= records;
      double stddev = Math.sqrt(meansum);
      map.put("StdDev", valToNiceS(stddev, autoFormat));
      double stderrdev = stddev/Math.sqrt(records);
      map.put("StdErrDev", valToNiceS(stderrdev, autoFormat));
      double lowConf = mean-(STD95CONF*stderrdev);
      map.put("LowerConf95%",valToNiceS(lowConf, autoFormat));
      double highConf = mean+(STD95CONF*stderrdev);
      map.put("HigherConf95%",valToNiceS(highConf, autoFormat));
    }
  }
  public ViewDepartureStatistics(long sid,long start, long stop) throws SQLException {
    connection = SQLWrapper.getConnection();
    PreparedStatement st = connection.prepareStatement("SELECT * FROM sl.statistics WHERE sid=? AND scheduleTime > ? AND scheduleTime < ? LIMIT 1000000");
    st.setLong(1, sid);
    st.setLong(2, start);
    st.setLong(3, stop);
    rs = st.executeQuery();
  }

  public ViewDepartureStatistics(String departure,long start, long stop) throws SQLException {
    connection = SQLWrapper.getConnection();
    PreparedStatement st = connection.prepareStatement("SELECT * FROM sl.statistics WHERE departureName=? AND scheduleTime > ? AND scheduleTime < ? LIMIT 1000000");
    st.setString(1, departure);
    st.setLong(2, start);
    st.setLong(3, stop);
    rs = st.executeQuery();
  }
  
  public ViewDepartureStatistics(long sid,String departure,long start, long stop) throws SQLException {
    connection = SQLWrapper.getConnection();
    PreparedStatement st = connection.prepareStatement("SELECT * FROM sl.statistics WHERE sid=? AND departureName=? AND scheduleTime > ? AND scheduleTime < ? LIMIT 1000000");
    st.setLong(1, sid);
    st.setString(2, departure);
    st.setLong(3, start);
    st.setLong(4, stop);
    rs = st.executeQuery();
  }

  public static void getData(HttpServletRequest request, 
                             Map<String,String> map) throws SQLException {
    Long sid = request.getParameter("sid") != null ? Long.parseLong(request.getParameter("sid")) : null;
    String departure = request.getParameter("departure") != null ? request.getParameter("departure") : null;
    long from = Long.valueOf(request.getParameter("from"));
    long to = Long.valueOf(request.getParameter("to"));
    boolean autoFormat = request.getParameter("autoFormat") != null;
    ViewDepartureStatistics stat = null;
    long time = System.currentTimeMillis();
    if(sid != null && departure != null) {
      stat = new ViewDepartureStatistics(sid,departure,from, to);
    } else if(sid!= null) {
      stat = new ViewDepartureStatistics(sid,from, to);      
    } else if(departure != null) {
      stat = new ViewDepartureStatistics(departure,from, to);
    }
    stat.computeData(map, autoFormat);
    stat.connection.close();
    time = System.currentTimeMillis()-time;
    map.put("QueryTime", valToNiceS(time, autoFormat));
    Debug.print(ViewDepartureStatistics.class, "Data computed in "+time+" ms");
  }
  public static void main(String[] s) throws SQLException {
    //long h24 = 1000*60*60*24;
    //ViewDepartureStatistics stat = new 
    //System.out.println(stat.computeData());
  }
}
