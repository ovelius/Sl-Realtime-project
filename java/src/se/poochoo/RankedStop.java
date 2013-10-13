package se.poochoo;

import java.util.HashSet;
import java.util.Set;

import se.locutus.db.PositionMapping;

public class RankedStop {

  public enum Matches {
    NAME_MATCH,
    DEPARTURE_MATCH,
    TOO_FAR_AWAY,
    USER_PROMOTION,
  }
  private PositionMapping positionMapping;
  private Set<Matches> rankMatches = new HashSet<Matches>();

  public RankedStop(PositionMapping positionMapping) {
    if (positionMapping == null) {
      throw new NullPointerException();
    }
    this.positionMapping = positionMapping;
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

  public String toString() {
    return positionMapping.toString(); 
  }
}
