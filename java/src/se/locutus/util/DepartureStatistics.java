package se.locutus.util;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;

import javax.servlet.http.HttpServletRequest;

import se.locutus.db.SQLWrapper;
import se.locutus.db.TrafficTypes;

public class DepartureStatistics extends Thread {

  private static boolean enabled = true;
  private static HashMap<String, DeviationTemp> deviations = new 
      HashMap<String, DeviationTemp>(); 
  private final HashMap<String, DeviationTemp> flushItems;
  public static final long MINUTES = 5*60*1000;
  private static TimedDataSample deviationSamples = new TimedDataSample(java.time.Clock.systemUTC(), 240, MINUTES);

  public static TimedDataSample getDeviationSamples() {
    return deviationSamples;
  }

  public static void setEnabled(boolean enabled) {
    DepartureStatistics.enabled = enabled;
  }

  private static class DeviationTemp {
    long sid;
    String departureName;
    long scheduleTime;
    long absdiff;
    long ts;

    public DeviationTemp(long sid,String departureName,long scheduleTime,long absdiff) {
      this.sid = sid;
      this.departureName = departureName;
      this.scheduleTime = scheduleTime;
      this.absdiff = absdiff;
      ts = Clock.currentTimeMillis();
    }

    boolean save() {
      try {
        Connection connection = SQLWrapper.PROVIDER.get();
        PreparedStatement p = connection.prepareStatement("INSERT INTO `statistics` (sid,departureName,scheduleTime,absdiff,ts,trafficType) VALUES (?,?,?,?,?,?) ON DUPLICATE KEY UPDATE "+
         "sid = VALUES(sid), departureName = VALUES(departureName), scheduleTime=VALUES(scheduleTime),absdiff= VALUES(absdiff),  ts=VALUES(ts), trafficType=VALUES(trafficType)");

        p.setLong(1, sid);
        p.setString(2, departureName);
        p.setLong(3, scheduleTime);
        p.setLong(4,absdiff);
        p.setLong(5, ts);
        p.setInt(6, TrafficTypes.trafficTypeFromDepartureName(departureName).mask);
 
        boolean success = p.executeUpdate() == 1;
        connection.close();
        return success;
      } catch (SQLException e) {
        e.printStackTrace();
        return false;
      }
    }
  }

  public static void createTable() {
    try {
      Connection connection = SQLWrapper.PROVIDER.get();
      Statement st = connection.createStatement();
      st.executeUpdate("CREATE TABLE IF NOT EXISTS `statistics` (`sid` INT NOT NULL ,"+
           "departureName VARCHAR(100) NOT NULL," +
           "scheduleTime BIGINT NOT NULL," +
           "absdiff BIGINT NOT NULL," +
           "ts BIGINT NOT NULL," +
           "trafficType INT DEFAULT 0," +
           "PRIMARY KEY(sid,scheduleTime,departureName)" +
           ")");
      connection.close();
    } catch (SQLException e) {
      e.printStackTrace();
    }
  }

  @Override
  public void run() {
    if(flushItems != null) {
      Debug.printFormat(getClass(), "Flushing departure statistics %s ", flushItems.size());
      if(flushItems.size() > 0) {
        for(DeviationTemp dt : flushItems.values()) {
          if(!dt.save()) {
            Debug.printFormat(getClass(), "Unable to save statistic: %s", dt);
          }
        }
        flushItems.clear();
      }
    }
  }

  public static void getStatistics(Map<String, String> map,
        HttpServletRequest request) {     
    map.put("ItemCount", ""+deviations.size());
   }


  public DepartureStatistics(HashMap<String,DeviationTemp> flushItems) {
    this.flushItems = flushItems;
  }

  public static final int FLUSH_SIZE = 50;
  private static Thread shutDownHook;

  public static void registerDeparture(long siteId,String lineDef,
      long scheduledTime, long expected) {
    if (!enabled) {
      return;
    }
    long absdiff = expected-scheduledTime;

    if (absdiff > 2*ViewDepartureStatistics.HOURS ||
        absdiff < -2*ViewDepartureStatistics.HOURS) {
      Debug.printFormat(DepartureStatistics.class, "Dropping insane record");
      return; 
    }

    // deviationSamples.collect(absdiff/1000.0);
    DeviationTemp dt = new DeviationTemp(siteId, lineDef,scheduledTime, absdiff);
    deviations.put(siteId+"_"+lineDef+"_"+expected, dt);
    if(deviations.size() > FLUSH_SIZE) {
      maybeFlush();
    }
    if(shutDownHook == null) {
      shutDownHook = new Thread() { @Override
      public void run() {
        if (SQLWrapper.isEnabled()) {
          for(DeviationTemp dt : deviations.values()) {
            if(!dt.save()) {
              Debug.printFormat(getClass(), "Unable to save statistic: %s", dt);
            }
          }
        }
      }};
      Runtime.getRuntime().addShutdownHook(shutDownHook);
    }
  }

  private static synchronized void maybeFlush() {
    if(deviations.size() > FLUSH_SIZE) {
      flush();
    }
  }

  private static void flush() {
    HashMap<String, DeviationTemp> temp = deviations;
    deviations = new HashMap<String, DeviationTemp>();
    new DepartureStatistics(temp).start();
  }

  public static void forceFlushForTest() {
    flush();
  }
  public static void clearAllForTest() {
    try {
      SQLWrapper.PROVIDER.get()
      .createStatement().executeUpdate("DELETE FROM `statistics`;");
    } catch (SQLException e) {
      e.printStackTrace();
    }
  }
  /**
   * @param args
   */
  public static void main(String[] args) {
    createTable();
    registerDeparture(22,"2 sofia", 300, 200); 
    registerDeparture(22,"2 sofia", 300, 200); 
    registerDeparture(22,"2 sofia", 700, 800); 
  }


}
