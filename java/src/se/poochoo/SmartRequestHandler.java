package se.poochoo;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import se.poochoo.DepartureFetcher.StopDepartures;
import se.poochoo.proto.Messages.ListItem;
import se.poochoo.proto.Messages.Score;
import se.poochoo.proto.Messages.SmartListData;
import se.poochoo.proto.Messages.SmartRequest;
import se.poochoo.proto.Messages.SmartResponse;
import se.poochoo.proto.Messages.SmartResponseHeader;

public class SmartRequestHandler {

  private StopSelector stopSelector;
  private DepartureFetcher departureFetcher;
  private DepartureSelector departureSelector;

  public SmartRequestHandler(StopSelector stopSelector,
      DepartureFetcher departureFetcher, DepartureSelector departureSelector) {
    this.stopSelector = stopSelector;
    this.departureFetcher = departureFetcher;
    this.departureSelector = departureSelector;
  }

  public SmartResponse handle(SmartRequest request) {
    int requestId = request.getRequestHeader().getId();
    SmartResponse.Builder response = SmartResponse.newBuilder();
    response.setRequestHeader(SmartResponseHeader.newBuilder().setId(requestId));

    try {
      return handleInternal(response, request);
    } catch (Exception exception) {
      // If there is an error return it.
      response.addAllListData(exceptionPrinter(exception));
      exception.printStackTrace();
      return response.build();
    }
  }

  private SmartResponse handleInternal(SmartResponse.Builder response, SmartRequest request) {
    Score.Builder scoreProtoType = null;
    if (request.hasDebug() && request.getDebug()) {
      scoreProtoType = Score.newBuilder();
    }
    // Determine what stops we should fetch departures for.
    List<Long> stopsToLoadDeparturesFrom = stopSelector.selectStopsFromQuery(
        request.getDeviceData(), request.getUserSelectionList(), scoreProtoType);

    // Load the departures from the stops we selected.
    Map<Long, StopDepartures> allDepartures =
        departureFetcher.getDeparturesFor(stopsToLoadDeparturesFrom);

    // From all the data we got, sort and determine the ones we should send to the user.
    List<SmartListData.Builder> sortedListData = departureSelector.selectFromDepartures(
        allDepartures, request.getUserSelectionList(), scoreProtoType); 

    // Finally build the response.
    for (SmartListData.Builder smartListDataItem : sortedListData) {
      response.addListData(smartListDataItem); 
    }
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
}
