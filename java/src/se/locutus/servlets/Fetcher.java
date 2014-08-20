package se.locutus.servlets;

import java.io.IOException;
import java.io.InputStream;
import java.net.SocketException;
import java.util.ArrayList;
import java.util.HashMap;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import se.locutus.DepartureRPC;
import se.locutus.DeviationsRPC;
import se.locutus.MessageRPC;
import se.locutus.MetroRPC;
import se.locutus.PositionRPC;
import se.locutus.connection.RPCRemote;
import se.locutus.db.SQLWrapper;
import se.locutus.udp.UdpTransportMain;
import se.locutus.util.Clock;
import se.locutus.util.Content;
import se.locutus.util.Debug;
import se.locutus.util.Stat;
import se.poochoo.UserFeedbackHandler;
import se.poochoo.proto.Messages.SmartResponse;

import com.google.inject.Inject;
import com.google.inject.Injector;
import com.google.inject.Provider;
import com.google.inject.Singleton;
import com.google.protobuf.GeneratedMessage;

/**
 * Servlet implementation class Fetcher
 */
@Singleton
public class Fetcher extends HttpServlet {
  public static Injector injector;
  private static final long serialVersionUID = 1L;
  private static Fetcher mInstance;
  private static UdpTransportMain udpTransport;

  private final RpcBundle rpcBundle;
  @Inject
  private Provider<SmartResponse> responseProvider;
  @Inject
  private UserFeedbackHandler userFeedbackHandler;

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
        injector.getInstance(DeviationsRPC.class),
        injector.getInstance(PositionRPC.class),
        injector.getInstance(MessageRPC.class),
        injector.getInstance(MetroRPC.class),
        injector.getInstance(DepartureRPC.class));

    for (RPCRemote r : rpcBundle.getRpcs()) {
      Debug.addStat(r);
    }

    if (udpTransport != null) {
      udpTransport.stop();
    }

    try {
      udpTransport = new UdpTransportMain();
      udpTransport.registerHandlersAndStart(rpcBundle);
    } catch (SocketException e) {
      System.err.println("Failed to load UDP transport");
      e.printStackTrace();
    }
    Runtime.getRuntime().addShutdownHook(new Thread() {
      @Override
      public void run() {
        if (udpTransport != null) {
          udpTransport.stop();
        }
      }
    });
  }

  private void writeResponse(HttpServletRequest request, HttpServletResponse response, HashMap<String,Object> map, boolean small) throws IOException {
    String json = Content.toJSON(map,small);
    response.setCharacterEncoding("UTF-8");
    response.setContentType("application/json");
    response.getWriter().print(json);
  }

  /**
   * @see HttpServlet#doGet(HttpServletRequest request, HttpServletResponse response)
   */
  @Override
  protected void doGet(HttpServletRequest request,
      HttpServletResponse response) throws ServletException, IOException {
    long time = Clock.currentTimeMillis();
    HashMap<String, Object> map = new HashMap<String,Object>();

    if(rpcBundle.parseMessage(request, response, map)) {
      return;
    }

    if (map.size() == 0) {
      Content.missing(response);
      return;
    }
    boolean small = request.getParameter("sm") != null;
    long ttime = (Clock.currentTimeMillis()-time);
    Debug.printFormat(getClass(), "request served in %s ms ", ttime);
    Stat.responseTime(ttime);
    writeResponse(request, response, map, small);  
  }


  private GeneratedMessage handleMessage(InputStream input) throws IOException {
    try {
      return this.responseProvider.get();
    } catch (RuntimeException e) {
      e.printStackTrace();
//      UserFeedbackRequest feedbackRequest = UserFeedbackRequest.parseFrom(bytes);
  //    return userFeedbackHandler.handle(feedbackRequest);
    }
    return null;
  }

  @Override
  protected void doPost(HttpServletRequest request,
      HttpServletResponse response) throws ServletException, IOException {
    String asciiData = request.getParameter("ascii");
    boolean asciiRequest = asciiData != null;
    GeneratedMessage responseMessage = responseProvider.get();
    if (asciiRequest) {
      String responseString = com.google.protobuf.TextFormat.printToString(responseMessage);
      response.getOutputStream().write(responseString.getBytes());
    } else {
      response.setContentType("application/octet-stream");
      response.getOutputStream().write(responseMessage.toByteArray());
    }
  }

  @Override
  public void destroy() {
    udpTransport.stop();
    SQLWrapper.close();
  }

}
