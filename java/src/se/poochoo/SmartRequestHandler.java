package se.poochoo;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import se.locutus.SynchronousDataFetcher;
import se.locutus.departuredata.StopDepartureData;
import se.locutus.util.Clock;
import se.locutus.util.Debug;
import se.locutus.util.ExceptionTracker;
import se.locutus.util.Stat;
import se.poochoo.VariableValues.Variable;
import se.poochoo.proto.Messages.DataSelector;
import se.poochoo.proto.Messages.ListItem;
import se.poochoo.proto.Messages.ListItem.ProximityAssessment;
import se.poochoo.proto.Messages.SmartListData;
import se.poochoo.proto.Messages.SmartRequest;
import se.poochoo.proto.Messages.SmartResponse;
import se.poochoo.proto.Messages.SmartResponseHeader;

import com.google.common.collect.Sets;
import com.google.inject.Inject;
import com.google.inject.Singleton;

@Singleton
public class SmartRequestHandler {

  private static SmartRequestHandler instance;
  private static BucketSaver<SmartRequest, SmartResponse> requestReponseSave =
      new BucketSaver<SmartRequest, SmartResponse>(10);
  private static BucketSaver<SmartRequest, Exception> requestExceptionSaver =
      new BucketSaver<SmartRequest, Exception>(10);

  private final StopSelector stopSelector;
  private final DepartureFetcher departureFetcher;
  private final DepartureSelector departureSelector;
  private final DeviationsHandler deviationsHandler;
  private final ProximityCalculator proximityCalculator;

  @Inject
  public SmartRequestHandler(
      StopSelector stopSelector,
      DepartureFetcher departureFetcher,
      DepartureSelector departureSelector,
      DeviationsHandler deviationsHandler,
      ProximityCalculator proximityCalculator) {
    this.stopSelector = stopSelector;
    this.departureFetcher = departureFetcher;
    this.departureSelector = departureSelector;
    this.deviationsHandler = deviationsHandler;
    this.proximityCalculator = proximityCalculator;
    instance = this;
  }

  public SmartResponse handle(SmartRequest request) {
    long startTime = Clock.currentTimeMillis();
    int requestId = request.getRequestHeader().getId();
    Statistics.reportApi(request.getRequestHeader().getApi());

    SmartResponse.Builder response = SmartResponse.newBuilder();
    SmartResponse builtResponse = null;
    response.setResponseHeader(SmartResponseHeader.newBuilder().setId(requestId));
    boolean debug = request.hasDebug() && request.getDebug();
    try {
      builtResponse = handleInternal(response, request, debug);
    } catch (Exception exception) {
      ExceptionTracker.reportException(exception);
      // If there is an error return it.
      response.addAllListData(exceptionPrinter(exception));
      requestExceptionSaver.addSample(request, exception);
      exception.printStackTrace();
      builtResponse = response.build();
    }
    // TODO: Make this nicer.
    if (builtResponse != null
        && builtResponse.getListDataCount() == 0
        && SynchronousDataFetcher.getFailureRate() > 80.0d) {
      throw new RuntimeException("Sl is down?");
    }
    // Collect response time.
    Stat.pooChooResponseTime(Clock.currentTimeMillis() - startTime);
    return builtResponse;
  }

  private SmartResponse handleInternal(
      SmartResponse.Builder response, SmartRequest request, boolean debug) {
    boolean searchQuery = requestIsSearchQuery(request);
    // Determine what stops we should fetch departures for.
    List<RankedStop> stopsToLoadDeparturesFrom =
        stopSelector.selectStopsFromQuery(request, debug ? response : null);
    Debug.printFormat(getClass(), "Selected stops %s", stopsToLoadDeparturesFrom);

    // Load the departures from the stops we selected.
    Map<Integer, StopDepartureData> allDepartures =
        departureFetcher.getDeparturesFor(
            stopsToLoadDeparturesFrom,
            searchQuery,
            request.getExplicitSelectorList(),
            debug ? response : null);

    Debug.printFormat(getClass(), "Fetched departures for %s stops \n%s",
        allDepartures.size(), allDepartures.keySet());

    // From all the data we got, sort and determine the ones we should send to the user.
    List<SmartListData.Builder> sortedListData = departureSelector.selectFromDepartures(
        allDepartures, request, debug); 

    // Finally build the response.
    Set<DataSelector> uniqueSelectors = Sets.newHashSet();
    int maxItems = VariableValues.getCurrentScoreFor(Variable.MAX_LIST_ITEMS);
    for (SmartListData.Builder smartListDataItem : sortedListData) {
      if (!smartListDataItem.hasSelector()
          || !smartListDataItem.hasDisplayItem()) {
        // Make sure never to send bad data to the client.
        continue;
      }
      if (response.getListDataCount() >= maxItems) {
        break;
      }
      if (VariableValues.getEnabledState(Variable.RETURN_UNIQUE_DEPARTURES)
          && request.getExplicitSelectorCount() == 0) {
        if (uniqueSelectors.contains(smartListDataItem.getSelector())) {
          continue;
        }
        uniqueSelectors.add(smartListDataItem.getSelector());
      }
      if (VariableValues.getEnabledState(Variable.POPULATE_WITH_DEVIATION_DATA)) {
        deviationsHandler.addDeviationMessage(smartListDataItem);
      }
      ProximityAssessment proximity = proximityCalculator.attachProximityDataToItem(smartListDataItem);
      // Maybe remove stuff that the user can't possible make it to. 
      if (VariableValues.getEnabledState(Variable.REMOVE_IMPOSSIBLE_DEPARTURES) &&
          !request.hasSearchQuery() &&
          request.getExplicitSelectorCount() == 0 && 
          proximity == ProximityAssessment.IMPOSSIBLE) {
        // Allow a later departures to show instead.
        uniqueSelectors.remove(smartListDataItem.getSelector());
        continue;
      }
      response.addListData(smartListDataItem); 
    }
    Statistics.report("returnedListItems", response.getListDataCount());
    Debug.printFormat(getClass(), "Sorted list of %s departures filtered to %s",
        sortedListData.size(), response.getListDataCount());

    SmartResponse builtResponse = response.build();
    requestReponseSave.addSample(request, builtResponse);
    return response.build();
  }

  private boolean requestIsSearchQuery(SmartRequest request) {
    if (request.hasSearchQuery() && request.getSearchQuery().hasQuery()) {
      return request.getSearchQuery().getQuery().length() > 0;
    }
    return false;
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
