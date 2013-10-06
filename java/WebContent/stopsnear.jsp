<%@ page language="java" contentType="text/html; UTF-8" import="se.locutus.*, se.locutus.db.*, java.util.*"
    pageEncoding="UTF-8"%>
    
    
<%
          ArrayList<PositionMapping>  pos = new ArrayList<PositionMapping>();
        HashMap<String,Object> map = new HashMap<String,Object>();
        double lng=0,lat = 0;
        boolean  extend= false;
        Trip trip = null;
        PositionMapping to =null;
        long toSid = 0;
        if( request.getParameter("lat") !=null) {
         lat = Double.parseDouble(request.getParameter("lat"));
        lng = Double.parseDouble(request.getParameter("lng"));

        String sTo = request.getParameter("to"); 
        if(  sTo != null && !sTo.equals("")) { 
        	toSid = Long.parseLong(request.getParameter("to"));
        	to = PositionQuery.getAndVerifyMapping(toSid);
        }
        extend = request.getParameter("extend") != null;


        if( extend) {
        	pos =  PositionQuery.findByCoordinates(lat, lng, 10000.0f);	  
        } else {
        	pos =PositionQuery.findByCoordinates(lat, lng, 0.0f);
        }

        if( toSid != 0)
        trip = Trips.weighPositions(to, pos,TripSerlvet.getFetcher(), null, lat, lng);

        pos = PosCalc.sortToNearest(lat,lng, pos, 0.0f, false);
        }
        %>    
    
<!DOCTYPE>
<html>
  <head>
    <meta http-equiv="content-type" content="text/html; charset=utf-8" />
    <title>Positions</title>

  </head>
  <body>
  	<form>
  	lat:<input name="lat" value="<%=lat%>" /> <br/>
  	lng:<input name="lng"  value="<%=lng%>"/> <br/>
  	resatill:<input name="to"  value="<%=toSid%>"/> <br/>
  	extend:<input type="checkbox" name="extend"/> <br/>
  	<input type="submit" />
  	</form>
  
    <h1>Visar <%=pos.size()%> hållplatser</h1>
    <ul>
       <% for( PositionMapping m : pos) { %>
                      <%=m.getName() %> - <%=m.getRealDistance(lat,lng) %>                              	
                          	<% } %>
    </ul>
  </body>
</html>