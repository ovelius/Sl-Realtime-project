package se.locutus;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import se.locutus.connection.RPCRemote;
import se.locutus.db.PositionCache;

public class PositionRPC implements RPCRemote {

  @Override
  public boolean parseMessage(HttpServletRequest request,
      HttpServletResponse response, HashMap<String, Object> messages)
      throws IOException {

    if(request.getParameter("lat")!= null && request.getParameter("lng")!= null) {
      /*double lat = Double.parseDouble(request.getParameter("lat"));
      double lng = Double.parseDouble(request.getParameter("lng"));
      if( lat != 0.0) {
        try {
        PositionCache.boxPopularity(lat, lng);
        }catch(Exception e) {
        e.printStackTrace(System.err);
        }
      }*/
    }
    if(request.getParameter("sid") != null) {
      long sid = Long.parseLong(request.getParameter("sid"));
      try {
        PositionCache.getAndVerifyMapping(sid);
      } catch(Exception e) {e.printStackTrace();};
    }
    return false;
  }

  @Override
  public void getStatistics(Map<String, String> map,HttpServletRequest request, boolean write) {
  }

}
