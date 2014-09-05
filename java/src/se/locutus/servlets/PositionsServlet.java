package se.locutus.servlets;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import se.locutus.Autocomplete;
import se.locutus.db.PosCalc;
import se.locutus.db.PositionMapping;
import se.locutus.db.PositionQuery;
import se.locutus.db.TrafficTypes.TrafficType;
import se.locutus.util.Content;

import com.google.inject.Inject;
import com.google.inject.Singleton;

@Singleton
public class PositionsServlet extends HttpServlet {
  private static final long serialVersionUID = 1L;
  
  @Inject
  private Autocomplete searcher;
  @Inject
  private PositionQuery positionQuery;

  @Override
  protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
    String q = request.getParameter("q");
    
    int trafficParamter = request.getParameter("t") != null
        ? Integer.parseInt(request.getParameter("t")) : 0;
    TrafficType trafficType = trafficParamter == 1
        ? TrafficType.METRO : TrafficType.UNKOWN;
    
    if( q != null) {
      response.setCharacterEncoding("UTF-8");
        response.setContentType("application/json");

        HashMap<String,Object> map = new HashMap<String,Object>();
        searcher.buildSuggestions(q.toLowerCase(), trafficType, map);
        String cjson = Content.toJSON(map, false);
        response.getOutputStream().write( cjson.getBytes("UTF8"));
    }
    
    if( request.getParameter("lat") != null) {
      double lat = Double.valueOf(request.getParameter("lat"));
      double lng = Double.valueOf(request.getParameter("lng"));
      float subD = request.getParameter("subD") == null ? 300f : Float.parseFloat(request.getParameter("subD"));
      ArrayList<PositionMapping> list = positionQuery.findByCoordinates(lat, lng, 0.0f);
        HashMap<String,Object> map = new HashMap<String,Object>();
      list =PosCalc.sortToNearest(lat, lng, list,  subD , true);
      
      ArrayList<String> names = new ArrayList<String>();
      ArrayList<String> sids = new ArrayList<String>();
      ArrayList<String> trafficTypes = new ArrayList<String>();
      for(PositionMapping m : list) {
        String dst = ""+m.getRealDistance(lat, lng);
        if(dst.contains("."))
          dst = dst.substring(0, dst.indexOf("."));
        
        names.add("'"+m.getName()+"'");
        sids.add("'"+m.getSid()+"'");
        trafficTypes.add("'"+m.getTrafficTypes()+"'");
      }
      map.put("names", names);
      map.put("sids", sids);
      map.put("types", trafficTypes);
      
      response.getWriter().print( Content.toJSON(map, false));
    }
    
  }

  /**
   * @see HttpServlet#doPost(HttpServletRequest request, HttpServletResponse response)
   */
  @Override
  protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
    // TODO Auto-generated method stub
  }

}
