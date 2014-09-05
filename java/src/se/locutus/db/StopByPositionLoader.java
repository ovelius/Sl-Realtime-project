package se.locutus.db;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import se.poochoo.proto.Messages.SelectionDeviceData;

import com.google.common.base.Throwables;
import com.google.common.cache.CacheLoader;
import com.google.common.collect.ImmutableSet;
import com.google.inject.Inject;
import com.google.inject.Provider;

/**
 * Loads stop by position.
 */
public class StopByPositionLoader
    extends CacheLoader<SelectionDeviceData.Position, ImmutableSet<Long>> {
  private static String SMALL_BOX_QUERY =
      "SELECT sid FROM position WHERE smallbox = ? OR smallbox = ? OR smallbox = ? OR smallbox = ?";
  private static String LARGE_BOX_QUERY =
      "SELECT sid FROM position WHERE largebox = ? OR largebox = ? OR largebox = ? OR largebox = ?";

  @Inject
  private Provider<Connection> connectionProvider;

  /**
   * Represents the position as four surrounding boxes.
   */
  private ImmutableSet<Long> findByBox(
      double lat, double lng, boolean small) {
    Box[] boxes = null;
    if (small) {
      boxes = PosCalc.getSmallBoxes(""+lat, ""+lng);
    } else {
      boxes = PosCalc.getLargeBoxes(""+lat, ""+lng);
    }
    return findByBoxQuery(boxes, small);
  }

  /**
   * Query the database for positions inside any of the boxes.
   */
  private ImmutableSet<Long> findByBoxQuery(Box[] boxes, boolean small) {
    try {
      ImmutableSet.Builder<Long> builder = ImmutableSet.builder();
      Connection connection = connectionProvider.get();
      PreparedStatement q = null;
      if (small)
        q = connection.prepareStatement(SMALL_BOX_QUERY);
      else
        q = connection.prepareStatement(LARGE_BOX_QUERY);

      for (int i =0; i<4; i++) {
        q.setString(i+1, boxes[i].toString());
      }
      ResultSet rs = q.executeQuery();
      while (rs.next()) { 
        builder.add(rs.getLong("sid"));
      }
      connection.close();
      return builder.build();
    } catch (SQLException e) {
      throw Throwables.propagate(e);
    }
  }

  @Override
  public ImmutableSet<Long> load(
      SelectionDeviceData.Position position) {
    // TODO: Pontentially search larger area if accuracy is low?
    // if (position.getAccuracy() < Box.SMALL_EAST_WEST) { //FIXME
    //  m = findByBox(lat,lng,true); 
    // }
    return findByBox(position.getLat(), position.getLng(), false);
  }
}
