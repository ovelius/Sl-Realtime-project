package se.poochoo;

import java.util.HashSet;
import java.util.Set;

import se.locutus.db.PositionMapping;

public class PositionMappingRanking {

  public enum Matches {
    NAME_MATCH,
    DEPARTURE_MATCH,
  }
  private PositionMapping positionMapping;
  private Set<Matches> rankMatches = new HashSet<Matches>();

  public PositionMappingRanking(PositionMapping positionMapping) {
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

  @Override
  public int hashCode() {
    return positionMapping.hashCode();
  }
  
  @Override
  public boolean equals(Object o) {
    if (o instanceof PositionMappingRanking) {
      return ((PositionMappingRanking)o).positionMapping.equals(positionMapping);
    }
    return false;
  }

  public String toString() {
    return positionMapping.toString(); 
  }
}
