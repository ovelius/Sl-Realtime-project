package se.locutus.servlets;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import se.locutus.MessageRPC;
import se.locutus.SyncrhonousTripFetcher;
import se.locutus.db.PosCalc;
import se.locutus.db.PositionQuery;
import se.locutus.db.PositionMapping;
import se.locutus.departuredata.Trip;
import se.locutus.departuredata.Trips;
import se.locutus.util.Clock;
import se.locutus.util.Content;
import se.locutus.util.Debug;
import se.locutus.util.Stat;


@WebServlet("/T")
public class TripSerlvet extends HttpServlet {
  private static final long serialVersionUID = 1L;
  private MessageRPC messages;

  /**
   * @see HttpServlet#HttpServlet()
   */
  public TripSerlvet() {
    messages = new MessageRPC();
  }
  public static SyncrhonousTripFetcher getFetcher() {
    return fetcher;
  }
  private static final SyncrhonousTripFetcher fetcher = new SyncrhonousTripFetcher();
  /**
   * @see HttpServlet#doGet(HttpServletRequest request, HttpServletResponse response)
   */
  @Override
  public void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {

    long time = Clock.currentTimeMillis();

    double lat = Double.parseDouble(request.getParameter("lat"));
    double lng = Double.parseDouble(request.getParameter("lng"));
    long toSid = Long.parseLong(request.getParameter("sid"));
    float walkD = request.getParameter("walkD") == null ? 700f : Float.parseFloat(request.getParameter("walkD"));
    float subD = request.getParameter("subD") == null ? 300f : Float.parseFloat(request.getParameter("subD"));
    long from  = request.getParameter("from") == null ? -1 : Long.parseLong(request.getParameter("from"));
    float acc = request.getParameter("acc") == null ? 0 : Float.parseFloat(request.getParameter("acc"));

    String tts = request.getParameter("tts");
    String t= request.getParameter("t");

    HashMap<String,Object> map = new HashMap<String,Object>();
    ArrayList<PositionMapping> list;

    if (lat != 0.0) {
      if (from == -1)
        list = PositionQuery.findByCoordinates(lat, lng, acc , walkD+Math.max(acc/2, 200) );
      else {
        list = new ArrayList<PositionMapping>();
        list.add(PositionQuery.getAndVerifyMapping(from));
      }
      PositionMapping dst = PositionQuery.getAndVerifyMapping(toSid);

      if( list == null || list.size() == 0) {
        Content.noStopClose(map);
      } else {
        if (dst.getRealDistance(lat, lng) <  (walkD+Math.max(acc/2, 200))) {
          Content.atHome(map);
        } else {
          if( list.size() > 1)
            list = PosCalc.sortToNearest(lat, lng, list, subD, false);

          if( from == -1)
          Debug.print(TripSerlvet.class,"Found:"+list.size()+" near position:"+lat+" "+lng+" list:"+list.toString());

          Trip trip = null;

          if( t == null)
            trip = Trips.weighPositions(dst, list, fetcher, map, lat, lng);
          else {
            trip = Trips.getByTime(dst, from, fetcher, map, t, lat, lng);
          }
          if( trip == null) {
            Content.noTrips(map);
          } else {
            Debug.print(TripSerlvet.class,"found trips:"+trip );
            trip.toMap(map, from != -1 && t != null, lat,lng,tts);
          }
          }
        }
    } else {
      Content.noPosition(map);
    }

    messages.parseMessage(request, response, map);

    String json = Content.toJSON(map, false);
    Content.setToUTF8JSON(response);

    long ttime = (Clock.currentTimeMillis()-time);
    Debug.print(TripSerlvet.class,"trip request served in "+ttime+" ms");
    Stat.responseTime(ttime);
    response.getWriter().print(json);
  }

  /**
   * @see HttpServlet#doPost(HttpServletRequest request, HttpServletResponse response)
   */
  @Override
  protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
    // TODO Auto-generated method stub
  }

}
