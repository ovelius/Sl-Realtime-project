package se.poochoo;

import java.util.HashMap;

public class ScoreValues {

  // TODO: Comment
  public enum DynamicScoreType {
    MAX_LIST_ITEMS(50),
    MAX_STOPS_TO_LOAD(3),

    SCORE_PER_KM(100),
    PROMOTE_SCORE(100),
    DEMOTE_SCORE(-200),
    SCORE_PER_MINUTE(20),
    SCORE_METRO(200),
    SCORE_SEARCH_QUERY_MATCH(3000),
    SCORE_SEARCH_QUERY_DEPARTURE_PREFIX_MATCH(500),
    SCORE_SEARCH_QUERY_DEPARTURE_CONTAINS_MATCH(300),
    SCORE_TRAIN(150),
    SCORE_TRAM(50),
    STOP_NEAR_CUTOFF_METERS(50*10*1000);

    public int VALUE;
    private DynamicScoreType(int value) {
      this.VALUE = value;
    }
  }

  private static HashMap<DynamicScoreType, Integer> scoreValues = new HashMap<DynamicScoreType, Integer>();

  static {
    for (DynamicScoreType type : DynamicScoreType.values()) {
      scoreValues.put(type, type.VALUE);
    }
  }

  public static int getCurrentScoreFor(DynamicScoreType type) {
    return scoreValues.get(type);
  }

  public static void setScoreForType(DynamicScoreType type, Integer value) {
    scoreValues.put(type, value);
  }

  public static HashMap<DynamicScoreType, Integer> getScoreValues() {
    return scoreValues;
  }
}
