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
import se.locutus.util.Clock;
import se.locutus.util.Debug;
import se.locutus.util.Stat;
import se.poochoo.DepartureFetcher;
import se.poochoo.DepartureSelector;
import se.poochoo.DeviationsHandler;
import se.poochoo.SmartRequestHandler;
import se.poochoo.StopSelector;
import se.poochoo.VariableValues;
import se.poochoo.VariableValues.Variable;
import se.poochoo.proto.Messages.SmartResponse;

public class UdpTransportMain {

  public static final int LISTEN_PORT = 1194;
  private static final int THREAD_COUNT = 30;
  private final TransportThreadPool threadPool;
  private final UdpProtoSocket udpTransport;
  private List<RPCRemote> registeredHandlers;
  private SmartRequestHandler smartRequestHandler;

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
    // TODO: Don't construct inline.
    smartRequestHandler = new SmartRequestHandler(
        new StopSelector(), new DepartureFetcher(), new DepartureSelector(), new DeviationsHandler());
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
        if (request.hasRequestData()) {
          handleAsRegularRequest(request);
        } else if (request.hasSmartRequestData()) {
          handleAsSmartRequest(request);
        }
      }
      return false;
    }

    private void handleAsRegularRequest(RequestDataWrapper request) {
      RequestData data = request.getRequestData();
      ResponseData.Builder responseBuilder = ResponseData.newBuilder();
      responseBuilder.setId(data.getId());
      if (data.getRequestType() != RequestType.PING) {
        long time = Clock.currentTimeMillis();
        for (RPCRemote handler : registeredHandlers) {
          handler.respondToProtoMessage(data, responseBuilder);
        }
        Stat.responseTime(Clock.currentTimeMillis() - time);
      }
      String line1 = responseBuilder.getLine1();
      int maxLength = VariableValues.getCurrentScoreFor(Variable.LEGACY_MAX_LINE1_LENGTH);
      if (line1 != null && line1.length() > maxLength) {
        responseBuilder.setLine1(line1.substring(0,maxLength));
      }
      udpTransport.sendResponse(request.getHeader(), responseBuilder.build());
    }

    private void handleAsSmartRequest(RequestDataWrapper request) {
      Debug.print(this.getClass(), "Handling SmartRequest:\n" + request);
      SmartResponse response = smartRequestHandler.handle(request.getSmartRequestData());
      Debug.print(this.getClass(), "SmartResponse:\n" + response);
      udpTransport.sendResponse(request.getHeader(), response);
    }
  }
}
