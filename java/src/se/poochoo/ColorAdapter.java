package se.poochoo;

import org.eclipse.jdt.annotation.Nullable;

import se.locutus.db.TrafficTypes.TrafficType;
import se.locutus.departuredata.DepartureData;
import se.locutus.departuredata.MetroDepartureData;
import se.poochoo.VariableValues.Variable;

public class ColorAdapter {

  public static final int UNKNOWN_COLOR = 0x0;

  public int colorFor(DepartureData data) {
    if (data.getTrafficType() != TrafficType.METRO) {
      return getColorFromDepartureProperties(
          data.getTrafficType(), data.getGroupOfLine());
    }
    return getColorForMetro(data.getGroupOfLine());
  }

  private int getColorFromDepartureProperties(
      TrafficType type, @Nullable String GroupOfLine) {
    if (type == TrafficType.TRAM) {
      return VariableValues.getCurrentScoreFor(Variable.TRAM_COLOR);
    }
    if (type == TrafficType.TRAIN) {
      return VariableValues.getCurrentScoreFor(Variable.TRAIN_COLOR);
    }
    if (type == TrafficType.BUS) {
      if ("blåbuss".equals(GroupOfLine)) {
        return VariableValues.getCurrentScoreFor(Variable.BUS_COLOR_BLUE);
      }
      return VariableValues.getCurrentScoreFor(Variable.BUS_COLOR_RED);
    }
    return UNKNOWN_COLOR;
  }

  private int getColorForMetro(String GroupOfLine) {
    if (GroupOfLine.contains("gröna")) {
      return VariableValues.getCurrentScoreFor(Variable.METRO_COLOR_GREEN);
    }
    if (GroupOfLine.contains("röda")) {
      return VariableValues.getCurrentScoreFor(Variable.METRO_COLOR_RED);
    }
    if (GroupOfLine.contains("blå")) {
      return VariableValues.getCurrentScoreFor(Variable.METRO_COLOR_BLUE);
    }
    throw new IllegalArgumentException("Unkown metro line " + GroupOfLine);
  }
}
