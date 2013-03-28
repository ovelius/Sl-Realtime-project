package se.locutus.udp;

import java.net.SocketException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;

import se.locutus.connection.RPCRemote;
import se.locutus.proto.Messages.RequestData;
import se.locutus.proto.Messages.RequestDataWrapper;
import se.locutus.proto.Messages.RequestType;
import se.locutus.proto.Messages.ResponseData;
import se.locutus.util.Debug;
import se.locutus.util.Stat;

public class UdpTransportMain {

  public static final int LISTEN_PORT = 1194;
  private static final int THREAD_COUNT = 30;
  private final TransportThreadPool threadPool;
  private final UdpProtoSocket udpTransport;
  private List<RPCRemote> registeredHandlers;

  public UdpTransportMain() throws SocketException {
    this(THREAD_COUNT, LISTEN_PORT);
  }

  public UdpTransportMain(int thread_count, int listen_port) throws SocketException {
    udpTransport = new UdpProtoSocket(listen_port);
    registeredHandlers = new ArrayList<RPCRemote>();
    threadPool = new TransportThreadPool(thread_count, new RequestReponseTask());
    Debug.addStat(udpTransport);
  }

  public void registerHandlersAndStart(RPCRemote ... handlers) {
    for (RPCRemote handler : handlers) {
      registeredHandlers.add(handler);
    }
    threadPool.start();
  }

  public void stop() {
    threadPool.stop();
    udpTransport.close();
  }

  private class RequestReponseTask implements Callable<Boolean> {
    @Override
    public Boolean call() {
      RequestDataWrapper request = udpTransport.getNextRequest();
      if (request != null) {
        RequestData data = request.getRequestData();
        ResponseData.Builder responseBuilder = ResponseData.newBuilder();
        responseBuilder.setId(data.getId());
        if (data.getRequestType() != RequestType.PING) {
          long time = System.currentTimeMillis();
          for (RPCRemote handler : registeredHandlers) {
            handler.respondToProtoMessage(data, responseBuilder);
          }
          Stat.responseTime(System.currentTimeMillis() - time);
        }
        udpTransport.sendResponse(request.getHeader(), responseBuilder.build());
      }
      return false;
    }
  }
}
