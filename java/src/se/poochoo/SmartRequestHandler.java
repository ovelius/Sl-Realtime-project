package se.poochoo;

import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import se.locutus.Autocomplete;
import se.locutus.departuredata.StopDepartureData;
import se.locutus.util.Debug;
import se.locutus.util.ExceptionTracker;
import se.locutus.util.TimedDataSample;
import se.poochoo.VariableValues.Variable;
import se.poochoo.fetchchain.ApiFailureFunction;
import se.poochoo.proto.Messages.DataSelector;
import se.poochoo.proto.Messages.ListItem;
import se.poochoo.proto.Messages.ListItem.ProximityAssessment;
import se.poochoo.proto.Messages.SmartListData;
import se.poochoo.proto.Messages.SmartRequest;
import se.poochoo.proto.Messages.SmartResponse;
import se.poochoo.proto.Messages.SmartResponseHeader;

import com.google.common.base.Stopwatch;
import com.google.common.collect.ImmutableList;
import com.google.common.collect.Maps;
import com.google.common.collect.Sets;
import com.google.inject.Inject;
import com.google.inject.Provider;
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
  private final Autocomplete autocomplete;
  private final TimedDataSample minuteSamples;
  private final ApiFailureFunction apiFailureFunction;
  private final Provider<ProximityCalculator> proximityCalculatorProvider;

  @Inject
  public SmartRequestHandler(
      StopSelector stopSelector,
      DepartureFetcher departureFetcher,
      DepartureSelector departureSelector,
      Autocomplete autocomplete,
      Clock clock,
      ApiFailureFunction apiFailureFunction,
      Provider<ProximityCalculator> proximityCalculatorProvider) {
    this.stopSelector = stopSelector;
    this.departureFetcher = departureFetcher;
    this.departureSelector = departureSelector;
    minuteSamples = new TimedDataSample(
        clock, 120, TimeUnit.MINUTES.toMillis(1));
    this.autocomplete = autocomplete;
    this.apiFailureFunction = apiFailureFunction;
    this.proximityCalculatorProvider = proximityCalculatorProvider;
  }

  public SmartResponse handle(SmartRequest request) {
    Stopwatch watch = Stopwatch.createStarted();
    int requestId = request.getRequestHeader().getId();
    Statistics.reportApi(request.getRequestHeader());

    SmartResponse.Builder response = SmartResponse.newBuilder();
    SmartResponse builtResponse = null;
    response.setResponseHeader(SmartResponseHeader.newBuilder().setId(requestId));
    boolean debug = request.getDebug();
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
    watch.stop();
    minuteSamples.collect(watch.elapsed(TimeUnit.MILLISECONDS) / 1000.0);
    return builtResponse;
  }

  private SmartResponse handleInternal(
      SmartResponse.Builder response, SmartRequest request, boolean debug) {
    boolean searchQuery = !request.getSearchQuery().getQuery().isEmpty();
    // Determine what stops we should fetch departures for.
    List<RankedStop> stopsToLoadDeparturesFrom =
        stopSelector.selectStopsFromQuery(request, debug ? response : null);
    Debug.printFormat(getClass(), "Selected stops %s", stopsToLoadDeparturesFrom);
    
    if (request.getStopInformationOnly()) {
      for (RankedStop stop : stopsToLoadDeparturesFrom) {
        response.addStopInformation(Adapter.stopInformationFromPositionMapping(stop.getPositionMapping()));
        }
      return response.build();
    }

    // Load the departures from the stops we selected.
    Map<Integer, Future<StopDepartureData>> allDepartures =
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

    ProximityCalculator proximityCalculator = proximityCalculatorProvider.get();

    // Finally build the response.
    Set<DataSelector> uniqueSelectors = Sets.newHashSet();
    Map<String, DataSelector> potentialEqualDepartures = Maps.newHashMap();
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
      // Look for an item that looks the same as a previous item.
      // This means StopName and DepartureName matches.
      String userVisibleKey = toVisibleKey(smartListDataItem);
      DataSelector existingSelector = potentialEqualDepartures.get(userVisibleKey); 
      if (existingSelector != null) {
        // An item that looks the same exists from a different stop.
        if (smartListDataItem.getSelector().getSid() != existingSelector.getSid()) {
          Statistics.report(getClass(), "removedVisibleDuplicateDifferentStop");
          continue;
        }
      }
      potentialEqualDepartures.put(userVisibleKey, smartListDataItem.getSelector());
      // TODO.
      // if (VariableValues.getEnabledState(Variable.POPULATE_WITH_DEVIATION_DATA)) {
      //  deviationsHandler.addDeviationMessage(smartListDataItem);
      // }
      ProximityAssessment proximity = proximityCalculator.attachProximityDataToItem(smartListDataItem);
      // Maybe remove stuff that the user can't possible make it to. 
      if (VariableValues.getEnabledState(Variable.REMOVE_IMPOSSIBLE_DEPARTURES) &&
          !searchQuery &&
          request.getExplicitSelectorCount() == 0 && 
          proximity == ProximityAssessment.IMPOSSIBLE) {
        // Allow a later departures to show instead.
        uniqueSelectors.remove(smartListDataItem.getSelector());
        continue;
      }
      response.addListData(smartListDataItem); 
    }
    Statistics.report(getClass(), "returnedListItems", response.getListDataCount());
    Debug.printFormat(getClass(), "Sorted list of %s departures filtered to %s",
        sortedListData.size(), response.getListDataCount());

    SmartResponse builtResponse = response.build();
    requestReponseSave.addSample(request, builtResponse);
    return response.build();
  }

  private List<SmartListData> exceptionPrinter(Exception exception) {
    if (apiFailureFunction.hasOutage()) {
      return returnExceptionAsOutage();
    }
    List<SmartListData> printed = new ArrayList<SmartListData>();
    printed.add(SmartListData.newBuilder()
        .setDisplayItem(ListItem.newBuilder()
            .setStopName("Server error")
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

  private List<SmartListData> returnExceptionAsOutage() {
    return ImmutableList.of(SmartListData.newBuilder()
        .setDisplayItem(ListItem.newBuilder()
            .setStopName("SL API Error")
            .setDepartureMessage(apiFailureFunction.getErrorMessage()))
        .build());
  }
  
  /**
   * Return a string key of how this item would look to the user.
   * "T-Centralen_11 Akalla" for example, is unique per stop + departure.
   */
  private String toVisibleKey(SmartListData.Builder builder) {
    ListItem item = builder.getDisplayItem();
    return item.getStopName() + "_" + item.getDepartureName();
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

  public TimedDataSample getMinuteSamples() {
    return minuteSamples;
  }
}
