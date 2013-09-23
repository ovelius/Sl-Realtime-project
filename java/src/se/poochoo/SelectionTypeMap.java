package se.poochoo;

import java.util.HashMap;
import java.util.List;

import se.locutus.db.PositionMapping;
import se.poochoo.ScoreValues.DynamicScoreType;
import se.poochoo.proto.Messages.DataSelector;
import se.poochoo.proto.Messages.SelectionUserData;
import se.poochoo.proto.Messages.SelectionUserData.SelectionType;

public class SelectionTypeMap {
  private HashMap<String, Integer> userDataSelectionsByKey =
      new HashMap<String, Integer>();

  public SelectionTypeMap(List<SelectionUserData> userData) {
    for (SelectionUserData userDataItem : userData) {
      DataSelector selector = userDataItem.getDataSelector();
      String key = buildKey(selector);
      userDataSelectionsByKey.put(key, fromSelectionType(userDataItem));
    }
  }

  private Integer fromSelectionType(SelectionUserData userDataItem) {
    int multiplier = userDataItem.hasMultiplier() ? userDataItem.getMultiplier() : 1;
    SelectionType selectionType = userDataItem.getSelectionType();
    switch (selectionType) {
      case BINARY_PROMOTE:
        return 100000;
      case PROMOTE:
        return multiplier * ScoreValues.getCurrentScoreFor(DynamicScoreType.PROMOTE_SCORE);
      case SUPPRESS:
        return -multiplier * ScoreValues.getCurrentScoreFor(DynamicScoreType.DEMOTE_SCORE);
      case BINARY_SUPPRESS:
        return -100000;
    }
    return 0;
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
