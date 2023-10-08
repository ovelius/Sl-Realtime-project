package se.locutus;

import java.io.IOException;
import java.util.HashMap;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import se.locutus.proto.Messages.RequestData;
import se.locutus.proto.Messages.ResponseData;

public interface RPCRemote {
  public boolean parseMessage(HttpServletRequest request,
      HttpServletResponse response,HashMap<String,Object> messages) throws IOException;
  public void respondToProtoMessage(RequestData input, ResponseData.Builder output);
}

