package se.poochoo;

import se.poochoo.VariableValues.Variable;

public class ColorAdapter {

  public static final int UNKNOWN_COLOR = 0x0;

  public static int getColorForGroupOf(String TransportMode) {
    if ("BLUEBUS".equals(TransportMode)) {
      return VariableValues.getCurrentScoreFor(Variable.BUS_COLOR_BLUE);
    }
    if ("BUS".equals(TransportMode)) {
      return VariableValues.getCurrentScoreFor(Variable.BUS_COLOR_RED);
    }
    return UNKNOWN_COLOR;
  }

  public static int getColorForMetro(String GroupOfLine) {
    if (GroupOfLine.contains("gröna")) {
      return VariableValues.getCurrentScoreFor(Variable.METRO_COLOR_GREEN);
    }
    if (GroupOfLine.contains("röda")) {
      return VariableValues.getCurrentScoreFor(Variable.METRO_COLOR_RED);
    }
    if (GroupOfLine.contains("blå")) {
      return VariableValues.getCurrentScoreFor(Variable.METRO_COLOR_BLUE);
    }
    return UNKNOWN_COLOR;
  }
}
