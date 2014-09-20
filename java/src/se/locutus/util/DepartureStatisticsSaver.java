package se.locutus.util;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.HashMap;

import se.locutus.db.SQLWrapper;
import se.locutus.util.DepartureStatistics.DeviationTemp;


public class DepartureStatisticsSaver extends Thread {
  private final HashMap<String, DeviationTemp> flushItems;

  public DepartureStatisticsSaver(HashMap<String,DeviationTemp> flushItems) {
    this.flushItems = flushItems;
  }

  @Override
  public void run() {
    if(flushItems != null) {
      Debug.printFormat(getClass(), "Flushing departure statistics %s ", flushItems.size());
      if(flushItems.size() > 0) {
        for(DeviationTemp dt : flushItems.values()) {
          if(save(dt)) {
            Debug.printFormat(getClass(), "Unable to save statistic: %s", dt);
          }
        }
        flushItems.clear();
      }
    }
  }

  boolean save(DeviationTemp deviationTemp) {
    try {
      Connection connection = SQLWrapper.PROVIDER.get();
      PreparedStatement p = connection.prepareStatement("INSERT INTO `statistics` (sid,departureName,scheduleTime,absdiff,ts,trafficType) VALUES (?,?,?,?,?,?) ON DUPLICATE KEY UPDATE "+
       "sid = VALUES(sid), departureName = VALUES(departureName), scheduleTime=VALUES(scheduleTime),absdiff= VALUES(absdiff),  ts=VALUES(ts), trafficType=VALUES(trafficType)");

      p.setLong(1, deviationTemp.sid);
      p.setString(2, deviationTemp.departureName);
      p.setLong(3, deviationTemp.scheduleTime);
      p.setLong(4, deviationTemp.absdiff);
      p.setLong(5, deviationTemp.ts);
      p.setInt(6, deviationTemp.trafficType.mask);

      boolean success = p.executeUpdate() == 1;
      connection.close();
      return success;
    } catch (SQLException e) {
      e.printStackTrace();
      return false;
    }
  }
}
