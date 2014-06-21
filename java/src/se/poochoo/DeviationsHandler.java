package se.poochoo;

import java.util.Map;

import com.google.inject.Inject;

import se.locutus.departuredata.DeviationJSON;
import se.locutus.departuredata.DeviationJSONData;
import se.locutus.util.Clock;
import se.locutus.util.ExceptionTracker;
import se.poochoo.VariableValues.Variable;
import se.poochoo.proto.Messages.DataSelector;
import se.poochoo.proto.Messages.SmartListData;

public class DeviationsHandler {

  @Inject
  public DeviationsHandler() {}

  private DeviationJSONData currentData = null;
  private Thread updateThread = null;

  public void addDeviationMessage(SmartListData.Builder listDataBuilder) {
    DataSelector selector = listDataBuilder.getSelector();
    if (maybeUpdateCurrentData()) {
      Map<Integer, DeviationJSON> data = currentData.getDeviations(selector.getSid());
      String name = listDataBuilder.getDisplayItem().getDepartureName();
      String[] lineNumberAndDestination = name.split(" ");
      if (lineNumberAndDestination.length == 2) {
        String lineNumberString = lineNumberAndDestination[0];
        if (Character.isDigit(lineNumberString.charAt(0))) {
          char lastChar = (lineNumberString.charAt(lineNumberString.length() - 1));
          if (!Character.isDigit(lastChar)) {
            lineNumberString = lineNumberString.substring(0, lineNumberString.length() - 1);
          }
          int lineNumber = Integer.parseInt(lineNumberString);
          DeviationJSON deviation = data.get(lineNumber);
          if (deviation != null) {
            listDataBuilder
                .getDisplayItemBuilder()
                .setDepartureMessage(formatDeviation(deviation));
          }
        }
      }
    }
  }

  private boolean maybeUpdateCurrentData() {
    long cacheTime = (VariableValues.getCurrentScoreFor(Variable.CACHE_TIME_DEVIATIONS) * 1000);
    if (currentData == null
        || (currentData.getCreated() + cacheTime < Clock.currentTimeMillis())) {
      doAsyncUpdate();
    }
    return currentData != null;
  }

  private synchronized void doAsyncUpdate() {
    if (updateThread == null) {
      updateThread = new Thread() {
        public void run() {
          DeviationJSONData newData;
          try {
            newData = new DeviationJSONData();
            currentData = newData;
            updateThread = null;
          } catch (Exception e) {
            e.printStackTrace();
            Statistics.report("error_loading_deviation_data");
            ExceptionTracker.reportException(e);
          }
        }
      };
      updateThread.start();
    }
  }

  private String formatDeviation(DeviationJSON deviation) {
    return deviation.getaHeader();
  }
}
