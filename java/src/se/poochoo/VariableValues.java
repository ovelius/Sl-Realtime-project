package se.poochoo;

import java.util.HashMap;

public class VariableValues {

  // TODO: Comment
  public enum Variable {
    MAX_LIST_ITEMS(50),
    MAX_STOPS_TO_LOAD(3),
    MAX_STOPS_TO_SELECT(20),

    SEARCH_QUERY_STOPS_RETURNED(20),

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
    STOP_NEAR_CUTOFF_METERS(7*1000);

    public int VALUE;
    private Variable(int value) {
      this.VALUE = value;
    }
  }

  private static HashMap<Variable, Integer> scoreValues = new HashMap<Variable, Integer>();

  static {
    for (Variable type : Variable.values()) {
      scoreValues.put(type, type.VALUE);
    }
  }

  public static int getCurrentScoreFor(Variable type) {
    return scoreValues.get(type);
  }

  public static void setScoreForType(Variable type, Integer value) {
    scoreValues.put(type, value);
  }

  public static HashMap<Variable, Integer> getScoreValues() {
    return scoreValues;
  }
}
