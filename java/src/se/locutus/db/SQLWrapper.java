package se.locutus.db;

import java.beans.PropertyVetoException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Statement;

import com.mchange.v2.c3p0.ComboPooledDataSource;
import com.mchange.v2.c3p0.DataSources;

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

  public SQLWrapper(boolean c3p0) {
    if (disabled) {
      throw new 
          RuntimeException("Database connection programmatically disabled");
    }
    String url = testMode ? TEST_URL : URL;
    String driver = testMode ? TEST_DRIVER : DRIVER;
    long t = System.currentTimeMillis();
    Debug.print(SQLWrapper.class, "Creating new SQL connection");
    try {
      if (c3p0) {
        connectionPool = new ComboPooledDataSource();
        connectionPool.setDriverClass(driver);
        connectionPool.setJdbcUrl(url);
        connectionPool.setUser("slrealtime");
        connectionPool.setPassword("keytronic");
        connectionPool.setMaxStatements(50);
        connectionPool.setDebugUnreturnedConnectionStackTraces(true);
        connectionPool.setUnreturnedConnectionTimeout(10);
      } else {
        Class.forName(driver);
        connection = DriverManager.getConnection(url, "slrealtime", "keytronic" );
        Runtime.getRuntime().addShutdownHook( this );
      }
      Debug.print(SQLWrapper.class, "Connection took "+(System.currentTimeMillis()-t)+"ms");
    } catch (ClassNotFoundException e) {
      e.printStackTrace();
    } catch (SQLException e) {
      e.printStackTrace();
    } catch (PropertyVetoException e) {
      e.printStackTrace();
    }
  }

  private Connection getConnection() throws SQLException {
    if (connectionPool != null) {
      return connectionPool.getConnection();
    } else {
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

  public static void testModeOn() {
    testMode = true;
    sql = null;
    //if (sql != null) {
//      close();
  //  }
    disabled = false;
  }

  public static void disable() {
    disabled = true;
  }

  public static void makeSureConnected() throws SQLException {
    if (sql == null  || sql.getConnection().isClosed())
      sql = new SQLWrapper(true);
  }

  public static Statement createStatement() {
    try {
      makeSureConnected();
      return sql.newStatement();
    } catch(SQLException e){
      e.printStackTrace();
      return null;
    }
  }

  public static PreparedStatement createPreparedStatement(String sq) {
    try {
      makeSureConnected();
      return sql.getConnection().prepareStatement(sq);
    } catch (SQLException e) {
      System.err.println("Query: " + sq);
      e.printStackTrace();
      return null;
    }
  }

  private Statement newStatement() {
    try {
      makeSureConnected();
      return getConnection().createStatement();
    }catch (SQLException e) {
      e.printStackTrace();
    }
    return null;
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

  public static void main(String[] s) {
   // SQLWrapper.testModeOn();
    Debug.enable();
    System.out.println(PositionCache.getAllStops(5, "Ki").toString());
    SQLWrapper.createPreparedStatement("SELECT * FROM position WHERE specificName like ? LIMIT 5");
  }

}
