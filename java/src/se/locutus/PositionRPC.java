package se.locutus;

import java.io.IOException;
import java.util.HashMap;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import se.locutus.proto.Messages.RequestData;
import se.locutus.proto.Messages.ResponseData.Builder;

import com.google.inject.Inject;

public class PositionRPC implements RPCRemote {

  @Inject
  private PositionMappingProvider positionMappingProvider;

  @Inject
  public PositionRPC() { }
  
  @Override
  public boolean parseMessage(HttpServletRequest request,
      HttpServletResponse response, HashMap<String, Object> messages)
      throws IOException {

    if(request.getParameter("sid") != null) {
      int sid = Integer.parseInt(request.getParameter("sid"));
      positionMappingProvider.getForSid(sid);
    }
    return false;
  }

  @Override
  public void respondToProtoMessage(RequestData input, Builder output) {
    positionMappingProvider.getForSid((int)input.getSiteId());
  }
}
