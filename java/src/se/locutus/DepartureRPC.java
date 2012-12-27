package se.locutus;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import se.locutus.connection.RPCRemote;
import se.locutus.servlets.Fetcher;
import se.locutus.util.Debug;
import se.locutus.util.Stat;

public class DepartureRPC implements RPCRemote {

  private SyncrhonousDataFetcher departureFetcher = 
      new SyncrhonousDataFetcher(false);
  private static DepartureRPC mInstance;
  public DepartureRPC() {
    mInstance = this;
  }
  public static SyncrhonousDataFetcher getDepartureFetcher() {
    return mInstance.departureFetcher;
  }

  public static String[] getDeparturesFromRequest(HttpServletRequest request) {
    String d = request.getParameter("d");
    String[] result;
    if (d != null) {
      result = d.split(",");
    } else {
      ArrayList<String> dp = new ArrayList<String>();
      int c = 1;
      while( request.getParameter("d" + c) != null) {
        String dd = request.getParameter("d"+c);
        dp.add(dd);
        c++;
      }
      result = new String[dp.size()];
      dp.toArray(result);
    }
    return result;
  }

  @Override
  public boolean parseMessage(HttpServletRequest request,
      HttpServletResponse response, HashMap<String, Object> map)
      throws IOException {

    if("3".equals(request.getParameter("t"))) {
      String[] departures = getDeparturesFromRequest(request);

      boolean small = request.getParameter("sm") != null;
      String sid = request.getParameter("sid");
      String tts = request.getParameter("tts");
      int minsec = request.getParameter("sec") != null ? 
                   Integer.parseInt(request.getParameter("sec")) : 120;
      boolean rtonly = request.getParameter("rt") != null;

      Debug.print(Fetcher.class,"loading..");
      if (departures == null || departures.length == 0) {
        departureFetcher.getAllDeparturesJSON(map, sid, rtonly);
      } else {
        departureFetcher.getDeparturesMap(map, sid, departures, small, minsec, tts);
      }
    }
    return false;
  }


  @Override
  public void getStatistics(Map<String, String> map,HttpServletRequest request, boolean write) {
    this.departureFetcher.getStatistics(map);
  }
}
