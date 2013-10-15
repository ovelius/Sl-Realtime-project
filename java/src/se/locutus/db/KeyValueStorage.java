package se.locutus.db;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Map;

import com.google.common.collect.Maps;

import se.locutus.util.Debug;
import se.locutus.util.ExceptionTracker;

public class KeyValueStorage {
  private static final String TABLE_NAME = "keyValueStorage";
  private static final String CREATE_TABLE = "CREATE TABLE IF NOT EXISTS `" + TABLE_NAME + "`" +
      "(`key` VARCHAR(50) NOT NULL , PRIMARY KEY(`key`),`value` VARCHAR(100) NOT NULL)";
  private static String INSERT_OR_UPDATE = "INSERT INTO " + TABLE_NAME + " (`key`,`value`) VALUES (?, ?)"+
      "ON DUPLICATE KEY UPDATE `value`=?;";
  private static String FETCH_ALL = "SELECT * FROM " + TABLE_NAME;
  private static String FETCH = "SELECT * FROM " + TABLE_NAME + " WHERE `key`= ?";
  private static String DELETE = "DELETE FROM " + TABLE_NAME + " WHERE `key`= ?";

  private static KeyValueStorage instance;
  public static KeyValueStorage getInstance() {
    if (instance == null) {
      instance = new KeyValueStorage();
    }
    return instance;
  }

  public KeyValueStorage() {
    try {
      Connection connection = SQLWrapper.getConnection();
      connection.createStatement().executeUpdate(CREATE_TABLE);
      connection.close();
    } catch (SQLException e) {
      ExceptionTracker.reportException(e);
      e.printStackTrace();
    }
  }

  public String get(String key) {
    try {
      Connection connection = SQLWrapper.getConnection();
      PreparedStatement statement = connection.prepareStatement(FETCH);
      statement.setString(1, key);
      ResultSet rs = statement.executeQuery();
      if (rs.next()) {
        return rs.getString("value");
      }
      connection.close();
    } catch (SQLException e) {
      ExceptionTracker.reportException(e);
      throw new RuntimeException(e);
    }
    return null;
  }

  public Map<String, String> getAll(String prefix) {
    Map<String, String> result = Maps.newHashMap();
    try {
      Connection connection = SQLWrapper.getConnection();
      PreparedStatement statement = connection.prepareStatement(FETCH_ALL);
      ResultSet rs = statement.executeQuery();
      while (rs.next()) {
        String key = rs.getString("key");
        if (prefix == null) {
          result.put(key, rs.getString("value"));
        } else if (key.startsWith(prefix)) {
          key = key.substring(prefix.length());
          result.put(key, rs.getString("value"));
        }
      }
      connection.close();
    } catch (SQLException e) {
      ExceptionTracker.reportException(e);
      throw new RuntimeException(e);
    }
    Debug.printFormat(getClass(), "Fetched %s KV entries", result.size());
    return result;
  }

  public void deleteFromDatabase(String key) { 
    try{
      Connection connection = SQLWrapper.getConnection();
      PreparedStatement st = connection.prepareStatement(DELETE);
      st.setString(1, key);
      st.executeUpdate();
      connection.close();
      Debug.printFormat(getClass(), "Deleted '%s'", key);
    } catch(Exception e){
      ExceptionTracker.reportException(e);
      e.printStackTrace();
    }
  }

  public void storeInDatabase(String key, String value) { 
    try{
      Connection connection = SQLWrapper.getConnection();
      PreparedStatement st = connection.prepareStatement(INSERT_OR_UPDATE);
      st.setString(1, key);
      st.setString(2, value);
      st.setString(3, value);
      st.executeUpdate();
      connection.close();
      Debug.printFormat(getClass(), "Stored '%s' -> '%s'", key, value);
    } catch(Exception e){
      ExceptionTracker.reportException(e);
      e.printStackTrace();
    }
  }
}
