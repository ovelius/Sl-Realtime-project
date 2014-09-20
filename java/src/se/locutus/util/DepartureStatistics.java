package se.locutus.util;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;

import se.locutus.db.SQLWrapper;
import se.locutus.db.TrafficTypes.TrafficType;
import se.locutus.departuredata.DepartureData;
import se.poochoo.Statistics;
import se.poochoo.VariableValues;
import se.poochoo.VariableValues.Variable;
import se.poochoo.function.Functions;

import com.google.inject.Inject;
import com.google.inject.Provider;
import com.google.inject.Singleton;

@Singleton
public class DepartureStatistics {
  private final boolean enabled;
  private HashMap<String, DeviationTemp> deviations = new 
      HashMap<String, DeviationTemp>(); 
  public final long MINUTES = 5*60*1000;
  private final TimedDataSample deviationSamples =
      new TimedDataSample(java.time.Clock.systemUTC(), 240, MINUTES);
  private final java.time.Clock clock;

  private DepartureStatistics(boolean enabled, java.time.Clock clock) {
    this.enabled = enabled;
    this.clock = clock;
  }

  public static Provider<DepartureStatistics> DISABLED_PROVIDER = new Provider<DepartureStatistics>() {
    @Inject
    private java.time.Clock clock;
    @Override
    public DepartureStatistics get() {
      return new DepartureStatistics(false, clock);
    }
  };

  public static Provider<DepartureStatistics> ENABLED_PROVIDER = new Provider<DepartureStatistics>() {
    @Inject
    private java.time.Clock clock;
    @Override
    public DepartureStatistics get() {
      return new DepartureStatistics(true, clock);
    }
  };

  public class DeviationTemp {
    final long sid;
    final String departureName;
    final long scheduleTime;
    final long absdiff;
    final long ts;
    final TrafficType trafficType;

    public DeviationTemp(DepartureData data, String departureName, long absdiff) {
      this.sid = data.getSiteId();
      this.departureName = departureName;
      this.scheduleTime = data.getTimeTabledDateTime().toEpochMilli();
      this.absdiff = absdiff;
      this.ts = clock.millis();
      this.trafficType = data.getTrafficType();
    }
  }

  public void registerDepartureDeviation(DepartureData data) {
    if (!enabled) {
      return;
    }
    // Don't store items that aren't realtime.
    if (!data.isRealtime()) {
      return;
    }
    long timeTableTime = data.getTimeTabledDateTime().toEpochMilli();
    // If expected time is > scheduled time the departure is late.
    long absdiff = data.getExpectedDateTime().toEpochMilli() - timeTableTime;

    if (absdiff > 2*ViewDepartureStatistics.HOURS ||
        absdiff < -2*ViewDepartureStatistics.HOURS) {
      Debug.printFormat(DepartureStatistics.class, "Dropping insane record");
      return; 
    }

    String departureName = Functions.DEPARTURE_NAME.apply(data);
    deviationSamples.collect(absdiff/1000.0);
    DeviationTemp dt = new DeviationTemp(data, departureName, absdiff);
    deviations.put(data.getSiteId() + "_" + departureName + timeTableTime, dt);
    if(deviations.size() > VariableValues.getCurrentScoreFor(Variable.FLUSH_STATISTICS_QUEUE_INTERVAL)) {
      maybeFlush();
    }
  }

  private synchronized void maybeFlush() {
    if(deviations.size() > VariableValues.getCurrentScoreFor(Variable.FLUSH_STATISTICS_QUEUE_INTERVAL)) {
      Statistics.report(getClass(), "DepartureStatisticsFlushed", deviations.size());
      flush();
    }
  }

  public TimedDataSample getDeviationSamples() {
    return deviationSamples;
  }

  private void flush() {
    HashMap<String, DeviationTemp> temp = deviations;
    deviations = new HashMap<String, DeviationTemp>();
    new DepartureStatisticsSaver(temp).start();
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
}
