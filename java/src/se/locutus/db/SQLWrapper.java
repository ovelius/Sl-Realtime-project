package se.locutus.db;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Statement;

import se.locutus.util.Debug;

public class SQLWrapper extends Thread {

  public static final String URL = "jdbc:mysql://anka.locutus.se:3307/sl?dontTrackOpenResources=true";
  public static final String TEST_URL = "jdbc:sqlite:./testdata/sql-data/sl.sqllite";
  private static boolean testMode = false;
  private static boolean disabled = false;
  private Connection con;

  private static SQLWrapper sql = null;

  public SQLWrapper() {
    if (disabled) {
      throw new 
          RuntimeException("Database connection programmatically disabled");
    }
    String url = testMode ? TEST_URL : URL;
    long t = System.currentTimeMillis();
    Debug.print(SQLWrapper.class, "Creating new SQL connection");
    try {
      Class.forName  ("com.mysql.jdbc.Driver");
      con = DriverManager.getConnection(url, "slrealtime", "keytronic" );
      Runtime.getRuntime().addShutdownHook( this );
      Debug.print(SQLWrapper.class, "Connection took "+(System.currentTimeMillis()-t)+"ms");
    } catch (ClassNotFoundException e) {
      e.printStackTrace();
    } catch (SQLException e) {
      e.printStackTrace();
    }
  }

  @Override
  public void run() {
    Debug.print(SQLWrapper.class,"Shutting down DB-connection");
    if( con != null) {
      try {
        con.close();
        con = null;
      } catch(Exception e) {};
    }
  }

  public static void testModeOn() {
    testMode = true;
    sql = null;
    disabled = false;
  }

  public static void disable() {
    disabled = true;
  }

  public static void makeSureConnected() throws SQLException {
    if (sql == null  || sql.con == null || sql.con.isClosed())
      sql = new SQLWrapper();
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
      return sql.con.prepareStatement(sq);
    } catch (SQLException e) {
      System.err.println("Query: " + sq);
      e.printStackTrace();
      return null;
    }
  }

  private Statement newStatement() {
    try {
      makeSureConnected();
      return con.createStatement();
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
