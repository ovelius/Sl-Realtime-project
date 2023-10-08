package se.locutus.ng;


import java.util.List;
import java.util.Set;

import com.google.common.base.Predicate;
import com.google.common.collect.FluentIterable;
import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableSet;
import com.google.common.collect.Sets;

import jakarta.inject.Inject;
import se.locutus.GenericDataLoadingCache;
import se.locutus.MessageRPC;
import se.locutus.PositionMappingProvider;
import se.locutus.db.Message;
import se.locutus.db.PositionMapping;
import se.locutus.departuredata.DepartureData;
import se.locutus.departuredata.SlApiError;
import se.locutus.departuredata.StopDepartureData;
import se.locutus.proto.Ng;
import se.locutus.proto.Ng.AllDepaturesResponseData;
import se.locutus.proto.Ng.ErrorType;
import se.locutus.proto.Ng.LineFilter;
import se.locutus.proto.Ng.LoadErrorResponse;
import se.locutus.proto.Ng.RequestData;
import se.locutus.proto.Ng.ResponseData;
import se.locutus.proto.Ng.ResponseHeader;
import se.locutus.proto.Ng.StopData;
import se.locutus.proto.Ng.StopDataRequest;
import se.locutus.proto.Ng.WidgetLoadResponseData;
import se.locutus.util.ExceptionTracker;
import se.poochoo.Statistics;
import se.poochoo.comparators.DepartureDataComparator;
import se.poochoo.function.DepartureDataExpiredPredicate;
import se.poochoo.function.ExpiredPredicateWithSelectors;
import se.poochoo.function.Functions;

public final class NgRequestHandler {
  private final GenericDataLoadingCache<Integer, StopDepartureData> dataCache;
  private final DepartureDataExpiredPredicate departureDataExpired;
  private final DepartureDataComparator comparator;
  private final NgAdapter ngAdapter;
  private final PositionMappingProvider mappingProvider;
  private final MessageRPC messageRPC;
  
  @Inject
  public NgRequestHandler(GenericDataLoadingCache<Integer, StopDepartureData> dataCache,
      DepartureDataExpiredPredicate departureDataExpired, DepartureDataComparator comparator,
      NgAdapter ngAdapter, PositionMappingProvider mappingProvider, MessageRPC messageRPC) {
    this.dataCache = dataCache;
    this.departureDataExpired = departureDataExpired;
    this.comparator = comparator;
    this.ngAdapter = ngAdapter;
    this.mappingProvider = mappingProvider;
    this.messageRPC = messageRPC;
  }
 
  private StopDepartureData forSingleStopWithDepatureFilter(
      int sid, ImmutableSet<String> deps) {
    ExpiredPredicateWithSelectors cachePredicate =
        ExpiredPredicateWithSelectors.forDepartureLists(deps, departureDataExpired);
    return dataCache.get(sid, cachePredicate);
  }
  
  private StopDepartureData forSingleStopWithLineFilter(
      int sid, List<LineFilter> lineFilter) {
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
    Statistics.reportNgApi(request.getRequestHeader().getApi());
    ResponseData.Builder resultBuilder = ResponseData.newBuilder()
        .setResponseHeader(ResponseHeader.newBuilder()
            .setId(request.getRequestHeader().getId()));
	  try {
		  return handleInternal(resultBuilder, request);
	  } catch (SlApiError e) {
	    // Started handling errors at API level 53
	    if (request.getRequestHeader().getApi() > 52) {
		  ExceptionTracker.reportException(e);
		  resultBuilder.setErrorResponse(LoadErrorResponse.newBuilder()
		      .setErrorType(ErrorType.SL_API_ERROR)
		      .setMessage(e.getMessage()));
	    } else {
	      throw e;
	    }
	  }
	  return resultBuilder.build();
  }
  
  public ResponseData handleInternal(ResponseData.Builder resultBuilder, RequestData request) {
    StopDataRequest stopDataRequest = request.getStopDataRequest();
    Message message = messageRPC.getMessageForApi(request.getRequestHeader().getApi());
    if (request.getPingRequest().getLocalTimestampMillis() != 0) {
      resultBuilder.setPingResponse(request.getPingRequest());
    } else if (stopDataRequest.getSiteId() != 0L) {
      int siteId = (int)stopDataRequest.getSiteId();
      if (stopDataRequest.getDeparturesFilter().getDeparturesCount() > 0) {
        Statistics.report(getClass(), "DeparturesFilter");
        ImmutableSet<String> filterForDepartures = ImmutableSet.copyOf(
            stopDataRequest.getDeparturesFilter().getDeparturesList());
        StopDepartureData depatureData = forSingleStopWithDepatureFilter(siteId, filterForDepartures);
        filterAndSetResponse(depatureData, 
            new Functions.MatchesDepartureString(filterForDepartures),
            resultBuilder.getLoadResponseBuilder());
        if (message.exists()) {
        	resultBuilder.getLoadResponseBuilder().setIdleMessage(message.getLongMessage());
        }
      } else if (stopDataRequest.getLineFilterCount() > 0) {
        Statistics.report(getClass(), "LineFilter");
        StopDepartureData depatureData = forSingleStopWithLineFilter(siteId, stopDataRequest.getLineFilterList());
        filterAndSetResponse(depatureData, 
            new Functions.MatchesLineFilter(stopDataRequest.getLineFilterList()),
            resultBuilder.getLoadResponseBuilder());
        if (message.exists()) {
        	resultBuilder.getLoadResponseBuilder().setIdleMessage(message.getLongMessage());
        }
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
    PositionMapping mapping = mappingProvider.getForSid(siteId);
    // Also get historical data.
    List<Ng.DepartureData> storedData = mapping.getDeparturesNg();
    
    builder.setStopData(StopData.newBuilder()
        .setLat(mapping.getLat())
        .setLng(mapping.getLng())
        .setSiteId(mapping.getSid())
        .setCanonicalName(mapping.getSpecificName())
        .setDisplayName(mapping.getName()));
    
    Set<Integer> added = Sets.newHashSet();
    for (DepartureData data : depatureData.getDepartureData()) {
      int hash = Functions.DEPARTURE_DATA_HASH.apply(data); 
      if (!added.contains(hash)) {
        builder.addDepatureData(ngAdapter.toProtoDepatureData(data));
        added.add(hash);
      }
    }
    for (Ng.DepartureData data : storedData) {
      int hash = Functions.DEPARTURE_NG_DATA_HASH.apply(data); 
      if (!added.contains(hash)) {
        builder.addDepatureData(data);
        added.add(hash);
      }
    }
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
  
  private void buildMapFromDepartureList(
      ImmutableList<DepartureData> filteredData,
      WidgetLoadResponseData.Builder responseBuilder) {
    if (filteredData.isEmpty()) {
      Statistics.report(getClass(), "NgNoTraffic");
      return;
    }
    Statistics.report(getClass(), "NgHasTraffic");
    Statistics.report(getClass(), "NgFilteredDataItemsReturned", filteredData.size());
    
    ngAdapter.toWidgetLoadData(filteredData, responseBuilder);
  }
}
