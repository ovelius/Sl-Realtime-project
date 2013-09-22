package se.poochoo;

import java.util.HashMap;
import java.util.List;

import se.locutus.db.PositionMapping;
import se.poochoo.proto.Messages.DataSelector;
import se.poochoo.proto.Messages.SelectionUserData;
import se.poochoo.proto.Messages.SelectionUserData.SelectionType;

public class SelectionTypeMap {
  private HashMap<String, SelectionType> userDataSelectionsByKey =
      new HashMap<String, SelectionType>();

  public SelectionTypeMap(List<SelectionUserData> userData) {
    for (SelectionUserData userDataItem : userData) {
      DataSelector selector = userDataItem.getDataSelector();
      String key = buildKey(selector);
      userDataSelectionsByKey.put(key, userDataItem.getSelectionType());
    }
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

  public SelectionType getSelectionTypeFor(DataSelector selector) {
    return userDataSelectionsByKey.get(buildKey(selector));
  }

  public SelectionType getSelectionTypeFor(PositionMapping postion) {
    return userDataSelectionsByKey.get(String.valueOf(postion.getSid()));
  }
}
