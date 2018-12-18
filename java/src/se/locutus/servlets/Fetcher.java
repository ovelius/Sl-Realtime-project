package se.locutus.servlets;

import java.io.IOException;
import java.net.SocketException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import se.locutus.DepartureRPC;
import se.locutus.MessageRPC;
import se.locutus.MetroRPC;
import se.locutus.PositionRPC;
import se.locutus.RPCRemote;
import se.locutus.departuredata.SlApiError;
import se.locutus.ng.NgRequestHandler;
import se.locutus.udp.UdpNgTransportMain;
import se.locutus.udp.UdpTransportMain;
import se.locutus.util.Content;
import se.locutus.util.Debug;
import se.locutus.util.ExceptionTracker;
import se.poochoo.Statistics;
import se.poochoo.VariableValues;
import se.poochoo.VariableValues.Variable;
import se.poochoo.fetchchain.AutoFetcher;

import com.google.common.base.Preconditions;
import com.google.common.base.Stopwatch;
import com.google.common.base.Throwables;
import com.google.inject.Inject;
import com.google.inject.Injector;
import com.google.inject.Provider;
import com.google.inject.Singleton;
import com.google.protobuf.GeneratedMessage;
import com.google.protobuf.GeneratedMessageV3;
import com.googlecode.protobuf.format.JsonFormat;

/**
 * Servlet implementation class Fetcher
 */
@Singleton
public class Fetcher extends HttpServlet {
  public static final String CONTENT_TYPE_JSON = "application/json";

  public static Injector injector;
  private static final long serialVersionUID = 1L;
  private static Fetcher mInstance;
  private static UdpTransportMain udpTransport;
  private static UdpNgTransportMain udpNgTransport;

  private final RpcBundle rpcBundle;
  @Inject
  private Provider<GeneratedMessageV3> responseProvider;
  @Inject
  private ScheduledExecutorService executorService;


  public static ArrayList<RPCRemote> getRPCs() {
    if (mInstance != null)
      return mInstance.rpcBundle.getRpcs();
    else 
      return null;
  }

  @Inject
  public Fetcher(Injector injector) {
    Fetcher.injector = injector;
    mInstance = this;
    rpcBundle = new RpcBundle(
        injector.getInstance(PositionRPC.class),
        injector.getInstance(MessageRPC.class),
        injector.getInstance(MetroRPC.class),
        injector.getInstance(DepartureRPC.class));
    executorService = injector.getInstance(ScheduledExecutorService.class);
    AutoFetcher autoFetcher = injector.getInstance(AutoFetcher.class);
    executorService.schedule(autoFetcher, 
        VariableValues.getCurrentScoreFor(Variable.AUTO_FETCH_STOPS_EVERY), TimeUnit.SECONDS);
    
    if (udpTransport != null) {
      udpTransport.shutdown();
    }
    if (udpNgTransport != null) {
      udpNgTransport.shutdown();
    }
    try {
      udpTransport = new UdpTransportMain(Preconditions.checkNotNull(executorService));
      udpTransport.registerHandlersAndStart(rpcBundle);
      udpNgTransport = new UdpNgTransportMain(executorService,
          injector.getInstance(NgRequestHandler.class));
      udpNgTransport.start(10);
    } catch (SocketException e) {
      Throwables.propagate(e);
    }
    Runtime.getRuntime().addShutdownHook(new Thread() {
      @Override
      public void run() {
        if (udpTransport != null) {
          udpTransport.shutdown();
        }
        if (udpNgTransport != null) {
          udpNgTransport.shutdown();
        }
        executorService.shutdownNow();
      }
    });
  }

  private void writeResponse(HttpServletRequest request, HttpServletResponse response, HashMap<String,Object> map, boolean small) throws IOException {
    String json = Content.toJSON(map,small);
    response.setCharacterEncoding("UTF-8");
    response.setContentType(CONTENT_TYPE_JSON);
    response.getWriter().print(json);
  }

  /**
   * @see HttpServlet#doGet(HttpServletRequest request, HttpServletResponse response)
   */
  @Override
  protected void doGet(HttpServletRequest request,
      HttpServletResponse response) throws ServletException, IOException {
    Debug.printFormat(getClass(), "GET: %s", request.getRequestURL());
    Stopwatch watch = Stopwatch.createStarted();
    HashMap<String, Object> map = new HashMap<String,Object>();

    try {
      if(rpcBundle.parseMessage(request, response, map)) {
        return;
      }
    } catch (SlApiError e) {
      ExceptionTracker.reportException(e);
      Statistics.report(getClass(), "SlApiErrorReturned");
      Content.slApiError(map);
    }

    if (map.size() == 0) {
      Content.missing(response);
      return;
    }
    boolean small = request.getParameter("sm") != null;
    watch.stop();
    Debug.printFormat(getClass(),
        "request served in %s ms ",
        watch.elapsed(TimeUnit.MILLISECONDS));
    writeResponse(request, response, map, small);  
  }

  @Override
  protected void doPost(HttpServletRequest request,
      HttpServletResponse response) throws ServletException, IOException {
    Stopwatch watch = Stopwatch.createStarted();
    String asciiData = request.getParameter("ascii");
    boolean asciiRequest = asciiData != null;
    boolean jsonRequest = CONTENT_TYPE_JSON.equals(request.getContentType());
    GeneratedMessageV3 responseMessage = responseProvider.get();
    watch.stop();
    Debug.printFormat(getClass(),
        "%s request served in %s ms ",
        responseMessage.getClass().getSimpleName(),
        watch.elapsed(TimeUnit.MILLISECONDS));
    if (jsonRequest) {
      response.setContentType(CONTENT_TYPE_JSON);
      String responseString = JsonFormat.printToString(responseMessage);
      response.getOutputStream().write(responseString.getBytes());
    } else if (asciiRequest) {
      String responseString = com.google.protobuf.TextFormat.printToString(responseMessage);
      response.getOutputStream().write(responseString.getBytes());
    } else {
      response.setContentType("application/octet-stream");
      response.getOutputStream().write(responseMessage.toByteArray());
    }
  }

  @Override
  public void destroy() {
    udpTransport.shutdown();
  }
}
