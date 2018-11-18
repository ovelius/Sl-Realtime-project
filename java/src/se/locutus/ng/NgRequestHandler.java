package se.locutus.ng;


import javax.inject.Inject;

import com.google.common.collect.FluentIterable;
import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableSet;

import se.locutus.GenericDataLoadingCache;
import se.locutus.departuredata.DepartureData;
import se.locutus.departuredata.StopDepartureData;
import se.locutus.proto.Ng.RequestData;
import se.locutus.proto.Ng.ResponseData;
import se.locutus.proto.Ng.ResponseHeader;
import se.locutus.proto.Ng.StopDataRequest;
import se.locutus.proto.Ng.WidgetLoadResponseData;
import se.poochoo.ColorAdapter;
import se.poochoo.LegacyAdapter;
import se.poochoo.Statistics;
import se.poochoo.comparators.DepartureDataComparator;
import se.poochoo.function.DepartureDataExpiredPredicate;
import se.poochoo.function.ExpiredPredicateWithSelectors;
import se.poochoo.function.Functions;
import se.poochoo.function.Functions.SecondsUntilDepartureFunction;

public final class NgRequestHandler {
  private final GenericDataLoadingCache<Integer, StopDepartureData> dataCache;
  private final DepartureDataExpiredPredicate departureDataExpired;
  private final DepartureDataComparator comparator;
  private final Functions.SecondsUntilDepartureFunction secondsUntilDeparture;
  private final ColorAdapter colorAdapter;
  
  @Inject
  public NgRequestHandler(GenericDataLoadingCache<Integer, StopDepartureData> dataCache,
      DepartureDataExpiredPredicate departureDataExpired, DepartureDataComparator comparator,
      SecondsUntilDepartureFunction secondsUntilDeparture, ColorAdapter colorAdapter) {
    this.dataCache = dataCache;
    this.departureDataExpired = departureDataExpired;
    this.comparator = comparator;
    this.secondsUntilDeparture = secondsUntilDeparture;
    this.colorAdapter = colorAdapter;
  }
 
  private StopDepartureData forSingleStopWithDepatureFilter(
      int sid, ImmutableSet<String> deps) {
    ExpiredPredicateWithSelectors cachePredicate =
        ExpiredPredicateWithSelectors.forDepartureLists(deps, departureDataExpired);
    return dataCache.get(sid, cachePredicate);
  }
  
  public ResponseData handle(RequestData request) {
    ResponseData.Builder resultBuilder = ResponseData.newBuilder()
        .setResponseHeader(ResponseHeader.newBuilder()
            .setId(request.getRequestHeader().getId()));
    StopDataRequest stopDataRequest = request.getStopDataRequest();

    if (request.getPingRequest().getLocalTimestampMillis() != 0) {
      resultBuilder.setPingResponse(request.getPingRequest());
    } else if (stopDataRequest.getSiteId() != 0L) {
      int siteId = (int)stopDataRequest.getSiteId();
      if (stopDataRequest.getDeparturesFilter().getDeparturesCount() > 0) {
        ImmutableSet<String> filterForDepartures = ImmutableSet.copyOf(
            stopDataRequest.getDeparturesFilter().getDeparturesList());
        StopDepartureData depatureData = forSingleStop(siteId, filterForDepartures);
        ImmutableList<DepartureData> filteredData = FluentIterable
            .from(depatureData.getDepartureData())
            .filter(new Functions.MatchesDepartureString(filterForDepartures))
            .toSortedList(comparator);
        WidgetLoadResponseData.Builder loadResponse = WidgetLoadResponseData.newBuilder();
        buildMapFromDepartureList(filteredData, loadResponse);
        resultBuilder.setLoadResponse(loadResponse);
      }
    }
    return resultBuilder.build();
  }
  
  
  private void buildMapFromDepartureList(
      ImmutableList<DepartureData> filteredData,
      WidgetLoadResponseData.Builder responseBuilder) {
    if (filteredData.isEmpty()) {
      Statistics.report(getClass(), "NgNoTraffic");
      return;
    }
    Statistics.report(getClass(), "NgHasTraffic");
    Statistics.report(getClass(), "NgFilteredDataItemsReturned", filteredData.size());
    
    DepartureData firstData = filteredData.get(0);
    responseBuilder.setLine1(String.format("%s %s", firstData.getLineNumber(), firstData.getDestination()));
    responseBuilder.setMinutes(LegacyAdapter.getMinutes(firstData, secondsUntilDeparture, false));
    responseBuilder.setColor(colorAdapter.colorFor(firstData));
    // WTF?
    int seconds = (int) (1 * secondsUntilDeparture.apply(firstData));
    responseBuilder.setSeconds(seconds);
 
    StringBuilder line2 = new StringBuilder();
    for (int i = 1; i<filteredData.size(); i++) {
      if (i > 4) break;
      line2.append(LegacyAdapter.toDisplayText(filteredData.get(i), secondsUntilDeparture, false));
      if (i != filteredData.size()-1 && i != 4) {
        line2.append(",  ");
      }
    }
    responseBuilder.setLine2(line2.toString());
  }
}
