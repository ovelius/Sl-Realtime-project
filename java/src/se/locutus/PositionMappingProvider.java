package se.locutus;

import se.locutus.db.PositionMapping;

/**
 * Grabs a PositionMapping (stop metadata).
 * Uses in-memory caching or loads from DB into in-memory caching.
 * As a last resort it will do a stop search to SL to try and grab
 * information.
 */
public interface PositionMappingProvider {
  public PositionMapping getForSid(int sid);
}
