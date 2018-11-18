package se.locutus.ng;


import java.util.Set;

import javax.inject.Inject;

import com.google.common.base.Predicate;
import com.google.common.collect.FluentIterable;
import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableSet;
import com.google.common.collect.Sets;

import se.locutus.GenericDataLoadingCache;
import se.locutus.PositionMappingProvider;
import se.locutus.db.PositionMapping;
import se.locutus.departuredata.DepartureData;
import se.locutus.departuredata.StopDepartureData;
import se.locutus.proto.Ng;
import se.locutus.proto.Ng.AllDepaturesResponseData;
import se.locutus.proto.Ng.LineFilter;
import se.locutus.proto.Ng.RequestData;
import se.locutus.proto.Ng.ResponseData;
import se.locutus.proto.Ng.ResponseHeader;
import se.locutus.proto.Ng.StopData;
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
  private final PositionMappingProvider mappingProvider;
  
  @Inject
  public NgRequestHandler(GenericDataLoadingCache<Integer, StopDepartureData> dataCache,
      DepartureDataExpiredPredicate departureDataExpired, DepartureDataComparator comparator,
      SecondsUntilDepartureFunction secondsUntilDeparture, ColorAdapter colorAdapter, PositionMappingProvider mappingProvider) {
    this.dataCache = dataCache;
    this.departureDataExpired = departureDataExpired;
    this.comparator = comparator;
    this.secondsUntilDeparture = secondsUntilDeparture;
    this.colorAdapter = colorAdapter;
    this.mappingProvider = mappingProvider;
  }
 
  private StopDepartureData forSingleStopWithDepatureFilter(
      int sid, ImmutableSet<String> deps) {
    ExpiredPredicateWithSelectors cachePredicate =
        ExpiredPredicateWithSelectors.forDepartureLists(deps, departureDataExpired);
    return dataCache.get(sid, cachePredicate);
  }
  
  private StopDepartureData forSingleStopWithLineFilter(
      int sid, LineFilter lineFilter) {
    ExpiredPredicateWithSelectors cachePredicate =
        ExpiredPredicateWithSelectors.forLineFilter(lineFilter, departureDataExpired);
    return dataCache.get(sid, cachePredicate);
  }
  
  private StopDepartureData forSingleStopAllDeps(int sid) {
    ExpiredPredicateWithSelectors cachePredicate =
        ExpiredPredicateWithSelectors.any(departureDataExpired);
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
        StopDepartureData depatureData = forSingleStopWithDepatureFilter(siteId, filterForDepartures);
        filterAndSetResponse(depatureData, 
            new Functions.MatchesDepartureString(filterForDepartures),
            resultBuilder.getLoadResponseBuilder());
      } else if (stopDataRequest.getLineFilter().getGroupOfLineId() != 0) {
        StopDepartureData depatureData = forSingleStopWithLineFilter(siteId, stopDataRequest.getLineFilter());
        filterAndSetResponse(depatureData, 
            new Functions.MatchesLineFilter(stopDataRequest.getLineFilter()),
            resultBuilder.getLoadResponseBuilder());
      } else {
        StopDepartureData depatureData = forSingleStopAllDeps(siteId);
        adaptAllDepatureData(siteId, depatureData, resultBuilder.getAllDepaturesResponseBuilder());
      }
    }
    return resultBuilder.build();
  }
  
  private void adaptAllDepatureData(
      int siteId,
      StopDepartureData depatureData,
      AllDepaturesResponseData.Builder builder) {
    Set<Integer> added = Sets.newHashSet();
    PositionMapping mapping = mappingProvider.getForSid(siteId);
    builder.setStopData(StopData.newBuilder()
        .setLat(mapping.getLat())
        .setLng(mapping.getLng())
        .setCanonicalName(mapping.getSpecificName())
        .setDisplayName(mapping.getName()));
    // TODO: Add historical departures from DB.
    for (DepartureData data : depatureData.getDepartureData()) {
      int hash = Functions.DEPARTURE_DATA_HASH.apply(data); 
      if (!added.contains(hash)) {
        builder.addDepatureData(toProtoDepatureData(data));
        added.add(hash);
      }
    }
  }
  
  private Ng.DepartureData toProtoDepatureData(DepartureData data) {
    return Ng.DepartureData.newBuilder()
        .setDirectionId(data.getJourneyDirection())
        .setColor(this.colorAdapter.colorFor(data))
        .setCanonicalName(canonicalName(data))
        .setGroupOfLineId(data.getGroupOfLineId())
        .build();     
  }
  
  private void filterAndSetResponse(
      StopDepartureData depatureData,
      Predicate<DepartureData> filterPredicate,
      WidgetLoadResponseData.Builder response) {
    ImmutableList<DepartureData> filteredData = FluentIterable
        .from(depatureData.getDepartureData())
        .filter(filterPredicate)
        .toSortedList(comparator);
    buildMapFromDepartureList(filteredData, response);
  }
  
  private String canonicalName(DepartureData data) {
    return String.format("%s %s", data.getLineNumber(), data.getDestination());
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
    responseBuilder.setLine1(canonicalName(firstData));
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
