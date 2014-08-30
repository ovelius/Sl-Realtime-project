package se.locutus.udp;

import java.net.SocketException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.TimeUnit;

import se.locutus.RPCRemote;
import se.locutus.proto.Messages.RequestData;
import se.locutus.proto.Messages.RequestDataWrapper;
import se.locutus.proto.Messages.RequestType;
import se.locutus.proto.Messages.ResponseData;
import se.locutus.util.Debug;
import se.poochoo.VariableValues;
import se.poochoo.VariableValues.Variable;

import com.google.common.base.Stopwatch;

public class UdpTransportMain {

  public static final int LISTEN_PORT = 1194 + 1; // For transition.
  private static final int THREAD_COUNT = 30;
  private final TransportThreadPool threadPool;
  private final UdpProtoSocket udpTransport;
  private final List<RPCRemote> registeredHandlers;

  public UdpTransportMain() throws SocketException {
    this(THREAD_COUNT, LISTEN_PORT);
  }

  public UdpTransportMain(int thread_count, int listen_port) throws SocketException {
    udpTransport = new UdpProtoSocket(listen_port);
    registeredHandlers = new ArrayList<RPCRemote>();
    threadPool = new TransportThreadPool(thread_count, new RequestReponseTask());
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
      Stopwatch watch = Stopwatch.createStarted();
      if (request != null) {
        if (request.hasRequestData()) {
          handleAsRegularRequest(request);
          watch.stop();
          Debug.printFormat(getClass(), "Handled UDP request in %s ms",
              watch.elapsed(TimeUnit.MILLISECONDS));
        } else if (request.hasSmartRequestData()) {
          throw new RuntimeException("Not implemented");
        }
      }
      return false;
    }

    private void handleAsRegularRequest(RequestDataWrapper request) {
      RequestData data = request.getRequestData();
      ResponseData.Builder responseBuilder = ResponseData.newBuilder();
      responseBuilder.setId(data.getId());
      if (data.getRequestType() != RequestType.PING) {
        for (RPCRemote handler : registeredHandlers) {
          handler.respondToProtoMessage(data, responseBuilder);
        }
      }
      String line1 = responseBuilder.getLine1();
      int maxLength = VariableValues.getCurrentScoreFor(Variable.LEGACY_MAX_LINE1_LENGTH);
      if (line1 != null && line1.length() > maxLength) {
        responseBuilder.setLine1(line1.substring(0,maxLength));
      }
      udpTransport.sendResponse(request.getHeader(), responseBuilder.build());
    }
  }
}
