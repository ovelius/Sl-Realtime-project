package se.poochoo;

import java.util.HashMap;

import se.poochoo.VariableValues.Variable;
import se.poochoo.proto.Messages.DataSelector;
import se.poochoo.proto.Messages.SelectionUserData;
import se.poochoo.proto.Messages.StopDataSelector;
import se.poochoo.proto.Messages.StopDataSelector.DepartureDataSelector;

import com.google.inject.Inject;

public class SelectionTypeMap {
  private final HashMap<String, Integer> userDataSelectionsByKey =
      new HashMap<String, Integer>();

  @Inject
  public SelectionTypeMap(SelectionUserData userData) {
    for (StopDataSelector stopDataSelector : userData.getPromotionsList()) {
      for (DepartureDataSelector selector : stopDataSelector.getDepartureDataSelectorList()) {
        String key = buildKey(stopDataSelector.getSid(), selector);
        userDataSelectionsByKey.put(key, fromSelectionType(selector, true));
        // Just from the departure - not the stop.
        String departureKey = buildKey(null, selector);
        userDataSelectionsByKey.put(departureKey,
            VariableValues.getCurrentScoreFor(
                Variable.PROMOTE_SCORE_SAME_DEPARTURE_DIFFERENT_STOP));
      }
    }
    for (StopDataSelector stopDataSelector : userData.getDemotionsList()) {
      for (DepartureDataSelector selector : stopDataSelector.getDepartureDataSelectorList()) {
        String key = buildKey(stopDataSelector.getSid(), selector);
        userDataSelectionsByKey.put(key, fromSelectionType(selector, false));
      }
    }
  }

  private Integer fromSelectionType(DepartureDataSelector selector, boolean promotion) {
    int multiplier = selector.hasMultiplier() ? selector.getMultiplier() : 1;
    int score = promotion
        ? VariableValues.getCurrentScoreFor(Variable.PROMOTE_SCORE)
        : VariableValues.getCurrentScoreFor(Variable.DEMOTE_SCORE);
    score *= multiplier;
    return score;
  }

  private String buildKey(Long sid, DepartureDataSelector selector) {
    StringBuilder sb = new StringBuilder();
    if (sid != null) {
      sb.append(sid);
    }
    if (selector.hasResourceHash()) {
      sb.append("_");
      sb.append(selector.getResourceHash());
    }
    if (selector.hasMetro() && selector.getMetro()) {
      sb.append("M");
    }
    return sb.toString();
  }

  private String buildKey(Long sid, DataSelector selector) {
    StringBuilder sb = new StringBuilder();
    if (sid != null) {
      sb.append(sid);
    }
    if (selector.hasResourceHash()) {
      sb.append("_");
      sb.append(selector.getResourceHash());
    }
    if (selector.hasMetro() && selector.getMetro()) {
      sb.append("M");
    }
    return sb.toString();
  }

  public int getScoreMultiplierFor(DataSelector selector) {
    Integer value = userDataSelectionsByKey.get(
        buildKey(selector.getSid(), selector)); 
    return value == null ? 0 : value;
  }

  public int getScoreMultiplierNoSidFor(DataSelector selector) {
    Integer value = userDataSelectionsByKey.get(
        buildKey(null, selector)); 
    return value == null ? 0 : value;
  }
}
