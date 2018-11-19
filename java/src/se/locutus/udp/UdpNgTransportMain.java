package se.locutus.udp;

import java.net.SocketException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.TimeUnit;

import se.locutus.ng.NgRequestHandler;
import se.locutus.proto.Ng;
import se.locutus.proto.Messages.RequestDataWrapper;
import se.locutus.util.Debug;
import se.poochoo.Statistics;

import com.google.common.base.Stopwatch;
import com.google.protobuf.InvalidProtocolBufferException;

public class UdpNgTransportMain {
  public static final int LISTEN_PORT = 1199;
  private final UdpNgProtoSocket udpTransport;
  private final ExecutorService executorService;
  private final NgRequestHandler handler;
  private boolean running = false;

  public UdpNgTransportMain(ExecutorService executorService,
      NgRequestHandler handler) throws SocketException {
    this.executorService = executorService;
    this.handler = handler;
    udpTransport = new UdpNgProtoSocket(LISTEN_PORT);
  }
  
  public void start(int taskCount) {
    running = true;
    for (int i = 0; i < taskCount; i++) {
      Debug.printFormat(getClass(), "Starting RequestReponseTask");
      executorService.submit(new RequestReponseTask()); 
    }
  }

  public void shutdown() {
    running = false;
    udpTransport.close();
  }

  private class RequestReponseTask implements Runnable {
    @Override
    public void run() {
      Debug.printFormat(getClass(), "Running Request/Response task..");
      while (running) {
        try {
          executeRequest(udpTransport.getNextRequest());
        } catch (Exception e) {
          Statistics.report(getClass(), "Error_" + e.getMessage());
          e.printStackTrace();
        }
      }
    }

    protected void executeRequest(RequestDataWrapper request) throws InvalidProtocolBufferException {
      Stopwatch watch = Stopwatch.createStarted();
      if (request != null) {
        Ng.RequestData requestData = Ng.RequestData.parseFrom(request.getCustomPayload());
        Ng.ResponseData responseData = handler.handle(requestData);
        udpTransport.sendResponse(request.getHeader(), responseData);
        watch.stop();
        Debug.printFormat(getClass(), "Handled UDP request in %s ms",
          watch.elapsed(TimeUnit.MILLISECONDS));
      }
    }
  }
}
