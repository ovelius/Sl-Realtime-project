package se.poochoo;

import java.util.HashMap;

import se.locutus.db.PositionMapping;
import se.poochoo.ScoreValues.DynamicScoreType;
import se.poochoo.proto.Messages.DataSelector;
import se.poochoo.proto.Messages.SelectionUserData;
import se.poochoo.proto.Messages.StopDataSelector;
import se.poochoo.proto.Messages.StopDataSelector.DepartureDataSelector;

public class SelectionTypeMap {
  private HashMap<String, Integer> userDataSelectionsByKey =
      new HashMap<String, Integer>();

  public SelectionTypeMap(SelectionUserData userData) {
    for (StopDataSelector stopDataSelector : userData.getPromotionsList()) {
      for (DepartureDataSelector selector : stopDataSelector.getDepartureDataSelectorList()) {
        String key = buildKey(stopDataSelector.getSid(), selector);
        userDataSelectionsByKey.put(key, fromSelectionType(selector, true));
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
        ? ScoreValues.getCurrentScoreFor(DynamicScoreType.PROMOTE_SCORE)
        : ScoreValues.getCurrentScoreFor(DynamicScoreType.DEMOTE_SCORE);
    score *= multiplier;
    return promotion ? score : -score;
  }

  private String buildKey(long sid, DepartureDataSelector selector) {
    StringBuilder sb = new StringBuilder();
    sb.append(sid);
    if (selector.hasResourceHash()) {
      sb.append("_");
      sb.append(selector.getResourceHash());
    }
    if (selector.hasMetro() && selector.getMetro()) {
      sb.append("M");
    }
    return sb.toString();
  }

  private String buildKey(DataSelector selector) {
    StringBuilder sb = new StringBuilder();
    sb.append(selector.getSid());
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
    Integer value = userDataSelectionsByKey.get(buildKey(selector)); 
    return value == null ? 0 : value;
  }

  public int getScoreMultiplierFor(PositionMapping postion) {
    Integer value = userDataSelectionsByKey.get(String.valueOf(postion.getSid()));
    return value == null ? 0 : value;
  }
}
