package se.poochoo;

import java.util.HashMap;
import java.util.Map;

import se.locutus.db.KeyValueStorage;
import se.locutus.db.SQLWrapper;
import se.locutus.util.Debug;
import se.poochoo.comparators.SmartListDataComparator;

public class VariableValues {

  private static String STORAGE_PREFIX = "_VariableValues";

  public enum VariableType {
    SCORE,
    INTEGER,
    TIME,
    DISTANCE,
    BOOLEAN,
  }

  public enum Variable {
    MAX_LIST_ITEMS(VariableType.INTEGER, 50, "Max items in the list returned from the server"),
    MAX_STOPS_TO_LOAD(VariableType.INTEGER, 3, "Max stops the server will fetch data from before combining the list"),
    MAX_STOPS_TO_SELECT(VariableType.INTEGER, 30, "Max stops that will be selected for sorting"),

    SEARCH_QUERY_STOPS_RETURNED(VariableType.INTEGER, 50, "How many stops that will be retuned when searching the database"),

    SCORE_PER_KM(VariableType.SCORE, 100, "Negative score per KM distance from stop"),
    PROMOTE_SCORE_SAME_DEPARTURE_DIFFERENT_STOP(VariableType.SCORE, 50, "Score for favorite departures but on different stops "),
    PROMOTE_SCORE(VariableType.SCORE, 200, "How much a list item is promoted for being the users favorite"),
    PROMOTE_STOP_SCORE(VariableType.SCORE, 150, "How much to promote a stop with favorites when sorting the stop list"),
    DEMOTE_SCORE(VariableType.SCORE, -200, "How much a list item is demoted for have been swiped away by the user. If below " + SmartListDataComparator.MINIUM_SCORE_FOR_INCLUSION + " departure will not show at all"),
    SCORE_PER_MINUTE(VariableType.SCORE, 20, "Negative score per minute for when the departure departs"),

    SCORE_METRO(VariableType.SCORE, 200, "When selecting stops, the stops with metro will be promoted this much"),
    SCORE_SEARCH_QUERY_MATCH(VariableType.SCORE, 3000, "Promote score added to stops that matches a search query"),
    SCORE_SEARCH_QUERY_DEPARTURE_PREFIX_MATCH(VariableType.SCORE, 500, "How much to promote a list item if the prefix of the departure matches the search query"),
    SCORE_SEARCH_QUERY_DEPARTURE_CONTAINS_MATCH(VariableType.SCORE, 300, "How much to promote a list item if the departure name contains the search query"),
    SCORE_TRAIN(VariableType.SCORE, 150, "Stops that have trains will be promote this much"),
    SCORE_TRAM(VariableType.SCORE, 50, "Stops that have trams will be promoted this much"),
    STOP_NEAR_CUTOFF_METERS(VariableType.DISTANCE, 7*1000, "Never load any data from stops that are further away than this (m)"),

    DEPARTURE_COUNT_BASE(VariableType.INTEGER, 100, "How many departures we need to get a full score from departure count"),
    SCORE_DEPARTURE_COUNT(VariableType.SCORE, 100, "Score for having DEPARTURE_COUNT_BASE departures or more"),

    CACHE_TIME_HAS_DEPARTURES(VariableType.TIME, 2 * 60, "How many seconds to do negative caching of stops that have no departures right now"),
    CACHE_TIME_NO_DEPARTURES(VariableType.TIME, 60 * 60, "How many Seconds to do negative caching of stops that have no departures registered ever"),
    CACHE_TIME_DEVIATIONS(VariableType.TIME, 30 * 60, "How long to cache deviation data before requesting an update"),
    WAIT_TIME_HTTP_RESPONSE(VariableType.TIME, 7*1000, "How long to wait for HTTPs connections to respond to a request"),
    HTTP_RETRIES(VariableType.INTEGER, 3, "How many times to retry loading HTTP data for all connections"),

    LEGACY_MAX_LINE1_LENGTH(VariableType.INTEGER, 25, "The maximum length of the first line in the legacy widget"),

    METRO_COLOR_GREEN(VariableType.INTEGER, 0xFF00FF00, "The color to use for the green metro line"),
    METRO_COLOR_RED(VariableType.INTEGER, 0xFFFF0000, "The color to use for the green red line"),
    METRO_COLOR_BLUE(VariableType.INTEGER, 0xFF0000FF, "The color to use for the blue metro line"),
    TRAM_COLOR(VariableType.INTEGER, 0xFFC0C0C0, "The color to use for trams"),
    TRAIN_COLOR(VariableType.INTEGER, 0xFFC0C0C0, "The color to use for trains"),
    BUS_COLOR_BLUE(VariableType.INTEGER, 0xFF0000FF, "The color to use for blue buses"),
    BUS_COLOR_RED(VariableType.INTEGER, 0x00FF0000, "The color to use for red buses"),

    OVERFLOW_REQUEST_FAILURE_RATIO(VariableType.INTEGER, 100, "The value for overflowing the request failure ratio counter"),
    RETURN_UNIQUE_DEPARTURES(VariableType.BOOLEAN, 0, "If we should make sure the list contains unique departures before being sent to the client"),
    POPULATE_WITH_DEVIATION_DATA(VariableType.BOOLEAN, 0, "If we should send deviation data with each list data item"),
    REMOVE_IMPOSSIBLE_DEPARTURES(VariableType.BOOLEAN, 0, "If we should remove departures we are certain the user will not make it to"),
    USE_JSON_DEPARTURES(VariableType.BOOLEAN, 1, "UNUSED: If we should use JSON when fetching departures from SL. Experimental."),
    USE_MIXED_TIMES(VariableType.BOOLEAN, 0, "If we should return all times as 'x min (hh:mm)'"),
    USE_EXTRA_WORKER_THREAD(VariableType.BOOLEAN, 1, "If we should load departures with multiple threads"),
    UPDATE_DEPARTURES_ON_EACH_LOAD(VariableType.BOOLEAN, 0, "If we should update the list of departures for a stop everytime we load it"),
    UPDATE_METRODEPARTURES_ON_EACH_LOAD(VariableType.BOOLEAN, 0, "If we should add metro departures to the stop everytime we load it");

    public final int VALUE;
    public final String COMMENT;
    public final VariableType TYPE;
    private Variable(VariableType type, int value, String comment) {
      this.TYPE = type;
      this.VALUE = value;
      this.COMMENT = comment;
    }
  }

  private static HashMap<Variable, Integer> scoreValues = new HashMap<Variable, Integer>();
  private static boolean loaded = false;

  private synchronized static void loadValues() {
    if (loaded) {
      System.err.println("Trying to reload values...");
      new Throwable().printStackTrace();
    }
    for (Variable type : Variable.values()) {
      scoreValues.put(type, type.VALUE);
      Debug.printFormat(VariableValues.class, "Putting default value for %s of %s", type, type.VALUE);
    }
    if (SQLWrapper.isEnabled()) {
      getScoreValues();
    }
    loaded = true;
  }

  public static int getCurrentScoreFor(Variable type) {
    if (!loaded) {
      loadValues();
    }
    return scoreValues.get(type);
  }

  public static boolean getEnabledState(Variable type) {
    if (!loaded) {
      loadValues();
    }
    return scoreValues.get(type) != 0;
  }

  public static void setEnabledState(Variable type, boolean enabled) {
    if (!loaded) {
      loadValues();
    }
    scoreValues.put(type, enabled ? 1 : 0);
  }

  public static void setScoreForType(String typeString, String valueString, boolean writeThrough) {
    Variable type;
    try {
      type = Variable.valueOf(typeString);
    } catch (IllegalArgumentException e) {
      System.err.println("Unable to parse variable type " + typeString);
      return;
    }
    Integer value = Long.decode(valueString).intValue();
    setScoreForType(type, value, writeThrough);
  }

  public static void setScoreForType(Variable type, Integer value, boolean writeThrough) {
    if (writeThrough) {
      KeyValueStorage.getInstance().storeInDatabase(STORAGE_PREFIX + type.toString(), String.valueOf(value));
    }
    scoreValues.put(type, value);
  }

  public static void setValueForTest(Variable variable, Integer value) {
    scoreValues.put(variable,  value);
  }

  public static HashMap<Variable, Integer> getScoreValues() {
    Map<String, String> stored = KeyValueStorage.getInstance().getAll(STORAGE_PREFIX);
    for (Map.Entry<String, String> entry : stored.entrySet()) {
      Debug.printFormat(VariableValues.class, "Loaded from db %s value %s", entry.getKey(), entry.getValue());
      setScoreForType(entry.getKey(), entry.getValue(), false);
    }
    return scoreValues;
  }
}
