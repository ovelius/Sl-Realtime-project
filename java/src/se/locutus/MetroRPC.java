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

import com.google.inject.Inject;

public class MetroRPC implements RPCRemote {
  @Inject
  private GenericDataLoadingCache<Integer, StopDepartureData> dataCache;
  @Inject
  private DepartureDataExpiredPredicate departureDataExpired;
  @Inject
  private LegacyAdapter adapter;

  private StopDepartureData forSingleStop(
      int sid) {
    ExpiredPredicateWithSelectors cachePredicate =
        ExpiredPredicateWithSelectors.any(departureDataExpired);
    return dataCache.get(sid, cachePredicate);
  }

  @Override
  public boolean parseMessage(HttpServletRequest request,
      HttpServletResponse response, HashMap<String, Object> map)
      throws IOException {

    if("1".equals(request.getParameter("t")) &&
       request.getParameter("sid")!= null) {
      boolean small = request.getParameter("sm") != null;
      int sid = Integer.valueOf(request.getParameter("sid"));
      String tts = request.getParameter("tts");
      int index = -1;
      index = request.getParameter("i") == null ? 
          index : Integer.parseInt(request.getParameter("i"));
      StopDepartureData data = forSingleStop(sid);
      adapter.getMetroJSON(data, map, index, small, tts);
    }
    return false;
  }

  @Override
  public void respondToProtoMessage(RequestData input, ResponseData.Builder output) {
    if (input.getRequestType() == RequestType.METRO) {
      HashMap<String, Object> returnValues = new HashMap<String, Object>();
      int index = input.hasMetroIndex() ? input.getMetroIndex() : -1;
      StopDepartureData data = forSingleStop((int)input.getSiteId());
      adapter.getMetroJSON(data, returnValues, index, input.getShortFormat(), input.getTextToSpeachLanguage());
      output.setLine1(returnValues.get("line1").toString());
      output.setLine2(returnValues.get("line2").toString());
      output.setMinutes(returnValues.get("min").toString());
    }
  }
}
