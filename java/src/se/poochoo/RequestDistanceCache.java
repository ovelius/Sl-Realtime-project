package se.poochoo;

import java.util.concurrent.ConcurrentMap;

import org.eclipse.jdt.annotation.Nullable;

import se.locutus.PositionMappingProvider;
import se.locutus.db.PositionMapping;
import se.poochoo.proto.Messages.SelectionDeviceData.Position;
import se.poochoo.proto.Messages.SmartRequest;

import com.google.common.base.Preconditions;
import com.google.common.collect.Maps;
import com.google.inject.Inject;
import com.google.inject.Provider;

/**
 * This class is used during the scope of the request to cache
 * distances from the user's position to any stop we might want
 * to know the distance to. 
 * 
 * Calculating the exact distance to a stop is a very expensive
 * operation.
 */
public final class RequestDistanceCache implements Provider<Position> {
  private final @Nullable Position position;
  private final PositionMappingProvider positionMappingProvider;

  // Threadsafe, just in case.
  private final ConcurrentMap<Long, Float> stopDistances =
      Maps.newConcurrentMap();

  @Inject
  public RequestDistanceCache(
      SmartRequest request, PositionMappingProvider positionMappingProvider) {
    this.positionMappingProvider = positionMappingProvider;
    position = PositionExtractor.fromRequest(request);
  }

  public float getDistanceTo(Long sid) {
    Preconditions.checkState(
        position != null, "No position available in request");
    Float distance = stopDistances.get(sid);
    if (distance == null) {
      // Calculate distance to the stop.
      PositionMapping mapping =
          positionMappingProvider.getForSid(sid.intValue());
      // This operation is very expensive.
      distance = mapping.getRealDistance(
          position.getLat(), position.getLng());
      stopDistances.put(sid, distance);
    }
    return distance;
  }

  public boolean hasPosition() {
    return position != null;
  }

  @Override
  public Position get() {
    return position;
  }
}
