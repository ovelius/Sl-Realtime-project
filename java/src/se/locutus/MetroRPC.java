package se.locutus;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import se.locutus.connection.RPCRemote;
import se.locutus.proto.Messages.RequestData;
import se.locutus.proto.Messages.RequestType;
import se.locutus.proto.Messages.ResponseData;

import com.google.inject.Inject;
import com.google.inject.name.Named;

public class MetroRPC implements RPCRemote {

  @Inject
  @Named("metro")
  private SynchronousDataFetcher metroFetcher;

  @Override
  public boolean parseMessage(HttpServletRequest request,
      HttpServletResponse response, HashMap<String, Object> map)
      throws IOException {

    if("1".equals(request.getParameter("t")) &&
       request.getParameter("sid")!= null) {
      boolean small = request.getParameter("sm") != null;
      String sid = request.getParameter("sid");
      String tts = request.getParameter("tts");
      int index = -1;
      index = request.getParameter("i") == null ? 
          index : Integer.parseInt(request.getParameter("i"));
      metroFetcher.getMetroJSON(map, sid, index, small, tts);
    }
    return false;
  }
  @Override
  public void getStatistics(Map<String, String> map,HttpServletRequest request, boolean write) {
    metroFetcher.getStatistics(map);
  }
  @Override
  public void respondToProtoMessage(RequestData input, ResponseData.Builder output) {
    if (input.getRequestType() == RequestType.METRO) {
      HashMap<String, Object> returnValues = new HashMap<String, Object>();
      String siteId = String.valueOf(input.getSiteId());
      int index = input.hasMetroIndex() ? input.getMetroIndex() : -1;
      metroFetcher.getMetroJSON(returnValues, siteId, index, input.getShortFormat(), 
          input.getTextToSpeachLanguage());
      output.setLine1(returnValues.get("line1").toString());
      output.setLine2(returnValues.get("line2").toString());
      output.setMinutes(returnValues.get("min").toString());
    }
  }
}
