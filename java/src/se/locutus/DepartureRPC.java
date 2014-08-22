package se.locutus;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import se.locutus.connection.RPCRemote;
import se.locutus.departuredata.StopDepartureData;
import se.locutus.proto.Messages.RequestData;
import se.locutus.proto.Messages.RequestType;
import se.locutus.proto.Messages.ResponseData;
import se.poochoo.LegacyAdapter;
import se.poochoo.fetchchain.FunctionChain;

import com.google.inject.Inject;

public class DepartureRPC implements RPCRemote {
  @Inject
  private FunctionChain functionChain;
  @Inject
  private LegacyAdapter adapter;

  public static String[] getDeparturesFromRequest(HttpServletRequest request) {
    String d = request.getParameter("d");
    String[] result;
    if (d != null) {
      result = d.split(",");
    } else {
      ArrayList<String> dp = new ArrayList<String>();
      int c = 1;
      while( request.getParameter("d" + c) != null) {
        String dd = request.getParameter("d"+c);
        dp.add(dd);
        c++;
      }
      result = new String[dp.size()];
      dp.toArray(result);
    }
    return result;
  }

  @Override
  public boolean parseMessage(HttpServletRequest request,
      HttpServletResponse response, HashMap<String, Object> map)
      throws IOException {
    if("3".equals(request.getParameter("t"))) {
      String[] departures = getDeparturesFromRequest(request);
      boolean small = request.getParameter("sm") != null;
      int sid = Integer.parseInt(request.getParameter("sid"));
      String tts = request.getParameter("tts");
      int minsec = request.getParameter("sec") != null ? 
                   Integer.parseInt(request.getParameter("sec")) : 120;
      boolean rtonly = request.getParameter("rt") != null;

      StopDepartureData data = functionChain.apply(sid);
      if (departures == null || departures.length == 0) {
        adapter.putAllDepartures(data, map, rtonly);;
      } else {
        adapter.getDeparturesMap(data, map, departures, small, minsec, tts);
      }
    }
    return false;
  }


  @Override
  public void getStatistics(Map<String, String> map,HttpServletRequest request, boolean write) {
    
  }

  @Override
  public void respondToProtoMessage(RequestData input, ResponseData.Builder output) {
    if (input.getRequestType() == RequestType.DEPARTURES) {
      HashMap<String, Object> returnValues = new HashMap<String, Object>();
      StopDepartureData data = functionChain.apply((int)input.getSiteId());
      if (input.hasDepartures()) {
        adapter.getDeparturesMap(
            data,
            returnValues,
            input.getDepartures().split(","),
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
