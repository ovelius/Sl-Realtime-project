package se.locutus.db;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashMap;

import se.locutus.util.Clock;
import se.locutus.util.Debug;
import se.locutus.util.ExceptionTracker;


public class Message {

  private static String SQL = "SELECT * FROM message WHERE api = ?";
  private String longMessage,shortMessage,url;
  private boolean forceUpdate;
  private int openCount,api;

  public String getUrl() {
    return url;
  }

  public void setUrl(String url) {
    this.url = url;
  }

  public int getApi() {
    return api;
  }

  public void setApi(int api) {
    this.api = api;
  }

  public int getOpenCount() {
    return openCount;
  }

  public void setLongMessage(String longMessage) {
    this.longMessage = longMessage;
    if (this.shortMessage == null) {
      this.shortMessage = longMessage;
    }
  }

  public void setForceUpdate(boolean forceUpdate) {
    this.forceUpdate = forceUpdate;
  }

  public static void createTable() {
    try {
      Connection connection =  SQLWrapper.PROVIDER.get();
      Statement st = connection.createStatement();
      st.executeUpdate("CREATE TABLE IF NOT EXISTS message(api INT NOT NULL ,PRIMARY KEY(api),"+
           "longMessage VARCHAR(30) NOT NULL," +
           "shortMessage VARCHAR(30) NOT NULL," +
           "url VARCHAR(500)," +
           "forceUpdate BIT DEFAULT 0,"+
           "openCount INT DEFAULT 0"+
           ")");
      connection.close();
    } catch (SQLException e) {
      ExceptionTracker.reportException(e);
      e.printStackTrace();
    }
  }

  public boolean isForceUpdate() {
    return forceUpdate;
  }


  public String getLongMessage() {
    return longMessage;
  }


  private long expires;
  
  public Message() {};
  
  public String getURL() {
    return url;
  }
  
  public void save() {
    Message.storeMessage(api, url, longMessage, shortMessage, forceUpdate,openCount);
  }
  
  public Message(int api) {
    this.api = -1;
    try {
      Connection connection =  SQLWrapper.PROVIDER.get();
      PreparedStatement prep = connection.prepareStatement(SQL);
      prep.setInt(1, api);

      ResultSet rs = prep.executeQuery();
      if( rs != null && rs.first()) {
        longMessage = rs.getString("longMessage").trim();
        url = rs.getString("url");
        shortMessage = rs.getString("shortMessage").trim();
        openCount = rs.getInt("openCount");
        forceUpdate = rs.getBoolean("forceUpdate");
        this.api = api;
        this.expires = Clock.currentTimeMillis() + 10*60*1000;
      }
      connection.close();
    } catch (SQLException e) {
      e.printStackTrace();
    }
  }

  public boolean exists () {
    return api != -1;
  }

  public boolean isForced() {
    return this.forceUpdate;
  }

  public void toJSON( HashMap<String,Object> map) {
    if( exists() ) {
      map.put("msg", longMessage);
      if( forceUpdate) {
        map.put("forceUpdate", true);
      }
      if( url != null && !url.equals("")) {
        map.put("url", "http://anka.locutus.se/F?msg="+api);
      }
    }
  }

  public void read() {
    openCount++;
  }

  public static Message storeMessage(int api, String url, String longMessage, String shortMessage, boolean forceUpdate) {
    return  storeMessage( api,  url,  longMessage, shortMessage, forceUpdate,0);
  }

  public static Message storeMessage(int api, String url, String longMessage, String shortMessage, boolean forceUpdate, int openCount) {
    try {
      Connection connection =  SQLWrapper.PROVIDER.get();
      PreparedStatement insert = connection.prepareStatement("INSERT INTO message(api,longMessage,shortMessage,url,forceUpdate,openCount) VALUES (?,?,?,?,? ,?) ON DUPLICATE KEY UPDATE "+
          "api = VALUES(api), longMessage = VALUES(longMessage), shortMessage= VALUES(shortMessage), url= VALUES(url), forceUpdate = VALUES(forceUpdate), openCount=VALUES(openCount);");
      insert.setInt(1, api);
      insert.setString(2, longMessage);
      insert.setString(3, shortMessage);
      insert.setString(4, url);
      insert.setBoolean(5, forceUpdate);
      insert.setInt(6, openCount);
      insert.executeUpdate();
      connection.close();
    } catch (SQLException e) {
      e.printStackTrace();
      return null;
    }
    return new Message(api);
  }
  
  @Override
  public String toString() {
    return api+" "+longMessage+" "+url;
  }
  public boolean expired() {
    return Clock.currentTimeMillis() > expires;
  }
  
  
  public String toHTMLTable() {
    return "<tr><td>"+api+"</td><td>"+longMessage+"</td><td>"+url+"</td><td>"+openCount+"</td>"+"</tr>";
  }
  
  public static ArrayList<Message> getAll() throws SQLException {
    ArrayList<Message> ls = new ArrayList<Message>();
    Connection connection =  SQLWrapper.PROVIDER.get();
    ResultSet rs = connection.createStatement().executeQuery("SELECT api FROM message");
    if( rs != null && rs.first()) {
      do {
        ls.add(new Message(rs.getInt("api")));
      } while( rs.next());
      connection.close();
    }
    return ls;
  }

  public static void main(String[] b) {
    Debug.enable();
    String url = "https://plus.google.com/u/0/communities/115624354906222791380";
    Message m = new Message(42);
    System.err.println(m.toString() + "opencount:" +m.getOpenCount());
    m.setUrl(url);
    m.save();
  }
}
