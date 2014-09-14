package se.poochoo;

import java.util.HashSet;
import java.util.Set;

import se.locutus.db.PositionMapping;

import com.google.common.base.Preconditions;

public class RankedStop {

  public enum Matches {
    /**
     * Name of this stop matches what the user searched for.
     */
    NAME_MATCH,
    /**
     * Name of a departure matches what the user searched for.
     */
    DEPARTURE_MATCH,
    /**
     * This stop is too far away. This can happen when the stop is marked as
     * a favorite but is too far away.
     */
    TOO_FAR_AWAY,
    /**
     * Stop is considered because a departure at the stop is promoted by the user.
     */
    USER_PROMOTION,
    /**
     * Stop is nearby.
     */
    NEARBY,
  }
  private final PositionMapping positionMapping;
  private final Set<Matches> rankMatches = new HashSet<Matches>();

  public RankedStop(PositionMapping positionMapping) {
    this.positionMapping = Preconditions.checkNotNull(positionMapping);
  }

  public void addMatch(Matches match) {
    rankMatches.add(match);
  }

  public boolean hasMatches() {
    return rankMatches.size() > 0;
  }

  public boolean hasMatch(Matches match) {
    return rankMatches.contains(match);
  }

  public PositionMapping getPositionMapping() {
    return positionMapping;
  }

  public boolean shouldLoadDepartures() {
    return !rankMatches.contains(Matches.TOO_FAR_AWAY) || hasSearchMatches();
  }

  public boolean hasSearchMatches() {
    return rankMatches.contains(Matches.DEPARTURE_MATCH)
        || rankMatches.contains(Matches.NAME_MATCH);
  }

  @Override
  public int hashCode() {
    return positionMapping.hashCode();
  }

  @Override
  public boolean equals(Object o) {
    if (o instanceof RankedStop) {
      return ((RankedStop)o).positionMapping.equals(positionMapping);
    }
    return false;
  }

  @Override
  public String toString() {
    return positionMapping.toString(); 
  }
}
