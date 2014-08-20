package se.locutus;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import se.locutus.connection.RPCRemote;
import se.locutus.db.PositionQuery;
import se.locutus.proto.Messages.RequestData;
import se.locutus.proto.Messages.ResponseData.Builder;
import se.locutus.util.ExceptionTracker;

import com.google.inject.Inject;

public class PositionRPC implements RPCRemote {

  @Inject
  private PositionQuery positionQuery;

  @Inject
  public PositionRPC() { }
  
  @Override
  public boolean parseMessage(HttpServletRequest request,
      HttpServletResponse response, HashMap<String, Object> messages)
      throws IOException {

    if(request.getParameter("sid") != null) {
      try {
        long sid = Long.parseLong(request.getParameter("sid"));
        positionQuery.getAndVerifyMapping(sid);
      } catch(Exception e) {
        ExceptionTracker.reportException(e);
        e.printStackTrace();
      };
    }
    return false;
  }

  @Override
  public void getStatistics(Map<String, String> map,HttpServletRequest request, boolean write) {
  }

  @Override
  public void respondToProtoMessage(RequestData input, Builder output) {
    positionQuery.getAndVerifyMapping(input.getSiteId());
  }
}
