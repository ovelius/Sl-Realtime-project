package se.locutus.connection;

import java.io.IOException;
import java.util.HashMap;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import se.locutus.proto.Messages.RequestData;
import se.locutus.proto.Messages.ResponseData;

public interface RPCRemote extends RPCStat {
  public boolean parseMessage(HttpServletRequest request,
      HttpServletResponse response,HashMap<String,Object> messages) throws IOException;
  public void respondToProtoMessage(RequestData input, ResponseData.Builder output);
}

