package se.locutus.servlets;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import se.locutus.connection.RPCRemote;
import se.locutus.proto.Messages.RequestData;
import se.locutus.proto.Messages.ResponseData.Builder;

import com.google.common.base.Preconditions;

public class RpcBundle implements RPCRemote {

  private final ArrayList<RPCRemote> rpcs = new ArrayList<RPCRemote>();
  public RpcBundle(RPCRemote ... rpcArray) {
    for (RPCRemote rpc : rpcArray) {
      rpcs.add(Preconditions.checkNotNull(rpc));
    }
  }

  @Override
  public void getStatistics(Map<String, String> map,
      HttpServletRequest request, boolean write) {
    for (RPCRemote rpc : rpcs) {
      rpc.getStatistics(map, request, write);
    }
  }

  @Override
  public boolean parseMessage(HttpServletRequest request,
      HttpServletResponse response, HashMap<String, Object> messages)
      throws IOException {
    for (RPCRemote rpc : this.rpcs) {
      if(rpc.parseMessage(request, response, messages)) {
        return true;
      }
    }
    return false;
  }

  @Override
  public void respondToProtoMessage(RequestData input, Builder output) {
    for (RPCRemote rpc : this.rpcs) {
      rpc.respondToProtoMessage(input, output);
    }
  }

  public ArrayList<RPCRemote> getRpcs() {
    return rpcs;
  }
}
