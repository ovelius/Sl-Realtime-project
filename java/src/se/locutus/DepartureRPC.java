package se.locutus;

import java.io.IOException;
import java.util.HashMap;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import se.locutus.connection.RPCRemote;
import se.locutus.departuredata.DepartureDataExpiredPredicate;
import se.locutus.departuredata.ExpiredPredicateWithSelectors;
import se.locutus.departuredata.StopDepartureData;
import se.locutus.proto.Messages.RequestData;
import se.locutus.proto.Messages.RequestType;
import se.locutus.proto.Messages.ResponseData;
import se.poochoo.LegacyAdapter;

import com.google.common.collect.ImmutableSet;
import com.google.inject.Inject;

public class DepartureRPC implements RPCRemote {
  @Inject
  private GenericDataLoadingCache<Integer, StopDepartureData> dataCache;
  @Inject
  private DepartureDataExpiredPredicate departureDataExpired;
  @Inject
  private LegacyAdapter adapter;

  private StopDepartureData forSingleStop(
      int sid, ImmutableSet<String> deps) {
    ExpiredPredicateWithSelectors cachePredicate =
        ExpiredPredicateWithSelectors.forDepartureLists(deps, departureDataExpired);
    return dataCache.get(sid, cachePredicate);
  }

  public static ImmutableSet<String> getDeparturesFromRequest(HttpServletRequest request) {
    ImmutableSet.Builder<String> builder = ImmutableSet.builder();
    String d = request.getParameter("d");
    if (d != null) {
      builder.add(d.split(","));
    } else {
      int c = 1;
      while (request.getParameter("d" + c) != null) {
        String dd = request.getParameter("d"+c);
        builder.add(dd);
        c++;
      }
    }
    return builder.build();
  }

  @Override
  public boolean parseMessage(HttpServletRequest request,
      HttpServletResponse response, HashMap<String, Object> map)
      throws IOException {
    if("3".equals(request.getParameter("t"))) {
      ImmutableSet<String> departures = getDeparturesFromRequest(request);
      boolean small = request.getParameter("sm") != null;
      int sid = Integer.parseInt(request.getParameter("sid"));
      String tts = request.getParameter("tts");
      int minsec = request.getParameter("sec") != null ? 
                   Integer.parseInt(request.getParameter("sec")) : 120;
      boolean rtonly = request.getParameter("rt") != null;

      StopDepartureData data = forSingleStop(sid, departures);
      if (departures.size() == 0) {
        adapter.putAllDepartures(data, map, rtonly);;
      } else {
        adapter.getDeparturesMap(data, map, departures, small, minsec, tts);
      }
    }
    return false;
  }

  @Override
  public void respondToProtoMessage(RequestData input, ResponseData.Builder output) {
    if (input.getRequestType() == RequestType.DEPARTURES) {
      HashMap<String, Object> returnValues = new HashMap<String, Object>();
      ImmutableSet<String> departures = ImmutableSet.of(input.getDepartures());
      StopDepartureData data = forSingleStop((int)input.getSiteId(), departures);
      if (input.hasDepartures()) {
        adapter.getDeparturesMap(
            data,
            returnValues,
            departures,
            input.getShortFormat(),
            input.getSecondsCutoff(),
            input.getTextToSpeachLanguage());
      } else {
        adapter.putAllDepartures(data, returnValues, input.getRealtimeDeparturesOnly());
      }
      output.setLine1(returnValues.get("line1").toString());
      output.setLine2(returnValues.get("line2").toString());
      output.setMinutes(returnValues.get("min").toString());
      if (returnValues.containsKey("s")) {
        output.setSeconds((Integer)returnValues.get("s"));
      }
    }
  }
}
