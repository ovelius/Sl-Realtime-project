package se.locutus.db;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import se.locutus.util.ExceptionTracker;
import se.poochoo.VariableValues;
import se.poochoo.VariableValues.Variable;

import com.google.common.cache.CacheLoader;
import com.google.common.collect.ImmutableSet;
import com.google.inject.Inject;
import com.google.inject.Provider;

/**
 * Loads stops from the database by searching for the stop name.
 */
public class StopByNameLoader extends CacheLoader<String, ImmutableSet<Long>> {
  @Inject
  private Provider<Connection> connectionProvider;

  @Override
  public ImmutableSet<Long> load(String q) throws Exception {
    ImmutableSet.Builder<Long> stops = ImmutableSet.builder();
    int limit = VariableValues.getCurrentScoreFor(Variable.SEARCH_QUERY_STOPS_RETURNED);
    String sql =
        "SELECT sid FROM position WHERE specificName like ? LIMIT " + limit;
    try {
      Connection connection = connectionProvider.get();
      PreparedStatement st = connection.prepareStatement(sql);
      st.setString(1, q + "%");
      ResultSet rs = st.executeQuery();
      while (rs.next()) {
        stops.add(rs.getLong("sid"));
      }
      connection.close();
    } catch (SQLException e) {
      ExceptionTracker.reportException(e);
      e.printStackTrace();
    }
    return stops.build();
  }
}
