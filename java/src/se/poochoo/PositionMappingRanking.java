package se.poochoo;

import se.locutus.db.PositionMapping;

public class PositionMappingRanking {

  private PositionMapping positionMapping;

  public PositionMappingRanking(PositionMapping positionMapping) {
    if (positionMapping == null) {
      throw new NullPointerException();
    }
    this.positionMapping = positionMapping;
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
