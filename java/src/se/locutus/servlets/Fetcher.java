package se.locutus.servlets;

import java.io.IOException;
import java.net.SocketException;
import java.util.ArrayList;
import java.util.HashMap;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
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
import se.locutus.proto.Messages.RequestData;
import se.locutus.proto.Messages.RequestType;
import se.locutus.proto.Messages.ResponseData;
import se.locutus.udp.UdpTransportMain;
import se.locutus.util.Content;
import se.locutus.util.Debug;
import se.locutus.util.Stat;
import se.poochoo.DepartureFetcher;
import se.poochoo.DepartureSelector;
import se.poochoo.SmartRequestHandler;
import se.poochoo.StopSelector;
import se.poochoo.proto.Messages.SmartRequest;
import se.poochoo.proto.Messages.SmartResponse;

/**
 * Servlet implementation class Fetcher
 */
@WebServlet(urlPatterns = {"/F"}, loadOnStartup=1)
public class Fetcher extends HttpServlet {
  private static final long serialVersionUID = 1L;
  private static Fetcher mInstance;
  private static UdpTransportMain udpTransport;

  private RpcBundle rpcBundle;
  private SmartRequestHandler smartRequestHandler;
  public static ArrayList<RPCRemote> getRPCs() {
    if (mInstance != null)
      return mInstance.rpcBundle.getRpcs();
    else 
      return null;
  }

  public Fetcher() {
    mInstance = this;
    rpcBundle = new RpcBundle(
        new DeviationsRPC(),
        new PositionRPC(),
        new MessageRPC(),
        new MetroRPC(),
        new DepartureRPC());

    smartRequestHandler = new SmartRequestHandler(
        new StopSelector(),
        new DepartureFetcher(),
        new DepartureSelector());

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
    long time = System.currentTimeMillis();
    Debug.print(Fetcher.class,"Got request, working...");
    HashMap<String, Object> map = new HashMap<String,Object>();

    if(rpcBundle.parseMessage(request, response, map)) {
      return;
    }

    if (map.size() == 0) {
      Content.missing(response);
      return;
    }
    boolean small = request.getParameter("sm") != null;
    long ttime = (System.currentTimeMillis()-time);
    Debug.print(Fetcher.class,"request served in "+ttime+" ms ");
    Stat.responseTime(ttime);
    writeResponse(request, response, map, small);  
  }

  @Override
  protected void doPost(HttpServletRequest request,
      HttpServletResponse response) throws ServletException, IOException {
    SmartRequest requestData = SmartRequest.parseFrom(request.getInputStream());
    SmartResponse smartResponse = smartRequestHandler.handle(requestData);

    response.setContentType("application/octet-stream");
    response.getOutputStream().write(smartResponse.toByteArray());
  }

  @Override
  public void destroy() {
    udpTransport.stop();
    SQLWrapper.close();
  }

}
