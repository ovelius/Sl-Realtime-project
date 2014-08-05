package se.locutus.db;

import java.beans.PropertyVetoException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

import com.mchange.v2.c3p0.ComboPooledDataSource;
import com.mchange.v2.c3p0.DataSources;

import se.locutus.util.Clock;
import se.locutus.util.Debug;

public class SQLWrapper extends Thread {

  public static final String URL = "jdbc:mysql://anka.locutus.se:3307/sl?dontTrackOpenResources=true";
  public static final String TEST_URL = "jdbc:sqlite:./testdata/sql-data/sl.sqllite";
  public static final String DRIVER = "com.mysql.jdbc.Driver";
  public static final String TEST_DRIVER = "org.sqlite.JDBC";
  private static boolean testMode = false;
  private static boolean disabled = false;
  private static SQLWrapper sql = null;

  private Connection connection;
  private ComboPooledDataSource connectionPool;
  private final String url;
  private final String userName;
  private final String password;

  public SQLWrapper(boolean c3p0) {
    if (disabled) {
      throw new 
          RuntimeException("Database connection programmatically disabled");
    }
    url = testMode ? TEST_URL : URL;
    String driver = testMode ? TEST_DRIVER : DRIVER;
    userName = "slrealtime";
    password = "keytronic";
    long t = Clock.currentTimeMillis();
    Debug.print(SQLWrapper.class, "Creating new SQL connection");
    try {
      if (c3p0) {
        connectionPool = new ComboPooledDataSource();
        connectionPool.setDriverClass(driver);
        connectionPool.setJdbcUrl(url);
        connectionPool.setUser(userName);
        connectionPool.setPassword(password);
        connectionPool.setMaxStatements(50);
        connectionPool.setDebugUnreturnedConnectionStackTraces(true);
        connectionPool.setUnreturnedConnectionTimeout(2);
      } else {
        Class.forName(driver);
        connection = DriverManager.getConnection(url, userName, password);
        Runtime.getRuntime().addShutdownHook( this );
      }
      Debug.print(SQLWrapper.class, "Connection took "+(Clock.currentTimeMillis()-t)+"ms");
    } catch (ClassNotFoundException e) {
      e.printStackTrace();
    } catch (SQLException e) {
      e.printStackTrace();
    } catch (PropertyVetoException e) {
      e.printStackTrace();
    }
  }

  public static Connection getConnection() throws SQLException {
    makeSureConnected();
    return sql.getConnectionInternal();
  }

  private Connection getConnectionInternal() throws SQLException {
    if (connectionPool != null) {
      return connectionPool.getConnection();
    } else {
      if (connection.isClosed()) {
        connection = DriverManager.getConnection(url, userName, password);
      }
      return connection;
    }
  }

  @Override
  public void run() {
    Debug.print(SQLWrapper.class,"Shutting down DB-connection");
    if( connection != null) {
      try {
        connection.close();
        connection = null;
      } catch(Exception e) {};
    }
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

  public static void setTestMode(boolean testMode) {
    SQLWrapper.testMode = testMode;
    if (sql != null) {
      close();
    }
    sql = null;
    disabled = false;
  }

  public static void disable() {
    disabled = true;
  }

  public static void makeSureConnected() throws SQLException {
    if (disabled) {
      throw new IllegalStateException("Database disabled!");
    }
    if (sql == null)
      sql = new SQLWrapper(true);
  }

  public static void close() {
    if (sql != null) {
      sql.run();
      sql = null;
    }
  }

  public static void enable() {
    disabled = false;
  }

  public static boolean isEnabled() {
    return !disabled;
  }

  public static void main(String[] s) {
   // SQLWrapper.testModeOn();
    Debug.enable();
    System.out.println(PositionQuery.getAllStops(5, "Ki").toString());
    //SQLWrapper.createPreparedStatement("SELECT * FROM position WHERE specificName like ? LIMIT 5");
  }

}
