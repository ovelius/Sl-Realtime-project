package se.locutus.db;

import java.beans.PropertyVetoException;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.concurrent.TimeUnit;

import se.locutus.util.Debug;

import com.google.common.base.Stopwatch;
import com.google.common.base.Throwables;
import com.google.inject.Inject;
import com.google.inject.Provider;
import com.google.inject.Singleton;
import com.mchange.v2.c3p0.ComboPooledDataSource;
import com.mchange.v2.c3p0.DataSources;

@Singleton
public class SQLWrapper extends Thread implements Provider<Connection> {

  public static Provider<Connection> PROVIDER;

  public static final String URL = "jdbc:mysql://anka.locutus.se:3307/sl?dontTrackOpenResources=true";
  public static final String TEST_URL = "jdbc:sqlite:./testdata/sql-data/sl.sqllite";
  public static final String DRIVER = "com.mysql.jdbc.Driver";
  public static final String TEST_DRIVER = "org.sqlite.JDBC";
  private static boolean testMode = false;
  private static boolean disabled = false;

  private ComboPooledDataSource connectionPool;
  private final String url;
  private final String userName;
  private final String password;

  @Inject
  public SQLWrapper() {
    url = testMode ? TEST_URL : URL;
    userName = "slrealtime";
    password = "keytronic";
    PROVIDER = this;
  }

  @Override
  public Connection get() {
    if (connectionPool == null) {
      makeSureConnected();
    }
    try {
      return connectionPool.getConnection();
    } catch (SQLException e) {
      Throwables.propagate(e);
    }
    return null;
  }

  public synchronized void makeSureConnected() {
    if (connectionPool != null) {
      return;
    }
    if (disabled) {
      throw new 
          RuntimeException("Database connection programmatically disabled");
    }
    String driver = testMode ? TEST_DRIVER : DRIVER;
    Stopwatch watch = Stopwatch.createStarted();
    Debug.printFormat(getClass(), "Creating SQL connection to %s", url);
    try {
      connectionPool = new ComboPooledDataSource();
      connectionPool.setDriverClass(driver);
      connectionPool.setJdbcUrl(url);
      connectionPool.setUser(userName);
      connectionPool.setPassword(password);
      connectionPool.setMaxStatements(50);
      connectionPool.setDebugUnreturnedConnectionStackTraces(true);
      connectionPool.setUnreturnedConnectionTimeout(8);
      watch.stop();
      Debug.printFormat(getClass(), "Connection took %s ms", watch.elapsed(TimeUnit.MILLISECONDS));
    } catch (PropertyVetoException e) {
      e.printStackTrace();
    }
  }

  @Override
  public void run() {
    Debug.printFormat(getClass(), "Shutting down DB connection");
    if (connectionPool != null) {
      try {
        DataSources.destroy(connectionPool);
      } catch (SQLException e) {
        // TODO Auto-generated catch block
        e.printStackTrace();
      }
      connectionPool = null;
    }
  }

  public void close() {
    run();
  }

  public static void setTestMode(boolean testMode) {
    SQLWrapper.testMode = testMode;
  }

  public static void setDisabled(boolean disabled) {
    SQLWrapper.disabled = disabled;
  }

  public static boolean isEnabled() {
    return !disabled;
  }
}
