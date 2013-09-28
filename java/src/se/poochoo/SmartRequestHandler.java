package se.poochoo;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import se.poochoo.DepartureFetcher.StopDepartures;
import se.poochoo.ScoreValues.DynamicScoreType;
import se.poochoo.proto.Messages.ListItem;
import se.poochoo.proto.Messages.SmartListData;
import se.poochoo.proto.Messages.SmartRequest;
import se.poochoo.proto.Messages.SmartResponse;
import se.poochoo.proto.Messages.SmartResponseHeader;

public class SmartRequestHandler {

  private static SmartRequestHandler instance;
  private static BucketSaver<SmartRequest, SmartResponse> requestReponseSave =
      new BucketSaver<SmartRequest, SmartResponse>(10);
  private static BucketSaver<SmartRequest, Exception> requestExceptionSaver =
      new BucketSaver<SmartRequest, Exception>(10);

  private StopSelector stopSelector;
  private DepartureFetcher departureFetcher;
  private DepartureSelector departureSelector;

  public SmartRequestHandler(StopSelector stopSelector,
      DepartureFetcher departureFetcher, DepartureSelector departureSelector) {
    this.stopSelector = stopSelector;
    this.departureFetcher = departureFetcher;
    this.departureSelector = departureSelector;
    instance = this;
  }

  public SmartResponse handle(SmartRequest request) {
    int requestId = request.getRequestHeader().getId();
    SmartResponse.Builder response = SmartResponse.newBuilder();
    response.setResponseHeader(SmartResponseHeader.newBuilder().setId(requestId));
    boolean debug = request.hasDebug() && request.getDebug();
    try {
      return handleInternal(response, request, debug);
    } catch (Exception exception) {
      // If there is an error return it.
      response.addAllListData(exceptionPrinter(exception));
      requestExceptionSaver.addSample(request, exception);
      exception.printStackTrace();
      return response.build();
    }
  }

  private SmartResponse handleInternal(
      SmartResponse.Builder response, SmartRequest request, boolean debug) {
    // Determine what stops we should fetch departures for.
    List<Long> stopsToLoadDeparturesFrom =
        stopSelector.selectStopsFromQuery(request, debug ? response : null);

    // Load the departures from the stops we selected.
    Map<Long, StopDepartures> allDepartures =
        departureFetcher.getDeparturesFor(stopsToLoadDeparturesFrom, debug ? response : null);

    // From all the data we got, sort and determine the ones we should send to the user.
    List<SmartListData.Builder> sortedListData = departureSelector.selectFromDepartures(
        allDepartures, request, debug); 

    // Finally build the response.
    int maxItems = ScoreValues.getCurrentScoreFor(DynamicScoreType.MAX_LIST_ITEMS);
    for (SmartListData.Builder smartListDataItem : sortedListData) {
      if (response.getListDataCount() >= maxItems) {
        break;
      }
      response.addListData(smartListDataItem); 
    }

    SmartResponse builtResponse = response.build();
    requestReponseSave.addSample(request, builtResponse);
    return response.build();
  }

  private List<SmartListData> exceptionPrinter(Exception exception) {
    List<SmartListData> printed = new ArrayList<SmartListData>();
    printed.add(SmartListData.newBuilder()
        .setDisplayItem(ListItem.newBuilder()
            .setDepartureName("Server error")
            .setDepartureTime("" + exception.getMessage()))
        .build());
    for (StackTraceElement element: exception.getStackTrace()) {
      printed.add(SmartListData.newBuilder()
          .setDisplayItem(ListItem.newBuilder()
              .setDepartureTime(element.getLineNumber()+ ":" + element.getMethodName())
              .setDepartureName("" + element.getFileName())).build());
    }
    return printed;
  }

  public static BucketSaver<SmartRequest, SmartResponse> getRequestReponseSave() {
    return requestReponseSave;
  }

  public static BucketSaver<SmartRequest, Exception> getRequestExceptionSaver() {
    return requestExceptionSaver;
  }

  public static SmartRequestHandler getInstance() {
    return instance;
  }
}
