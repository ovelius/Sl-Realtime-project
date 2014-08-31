<%@ page language="java" contentType="text/html; UTF-8" import="se.locutus.db.*, se.locutus.servlets.Fetcher, java.util.*"
    pageEncoding="UTF-8"%>
    
    
<%
          if( !"kan flyga".equals(request.getParameter("anka") ))  {
        	return;
        }

        int limit = request.getParameter("limit") == null ? 100 : Integer.parseInt( request.getParameter("limit"));
        ArrayList<String>  vars = Fetcher.injector.getInstance(PositionQuery.class).getAllStops(limit, request.getParameter("q"));
        %>    
    
<!DOCTYPE>
<html>
  <head>
    <meta http-equiv="content-type" content="text/html; charset=utf-8" />
    <title>Rectangle Overlay</title>

    <style type="text/css">
      #map {
        width: 100%;
        height: 100%;
      }
    </style>
    
   

    <script type="text/javascript" src="http://maps.google.com/maps/api/js?sensor=false"></script>

    <script type="text/javascript">
    
   
      // Global variables
      var map;
    
     
     
      /**
       * Called on the initial page load.
       */
      function init() {
        map = new google.maps.Map(document.getElementById('map'), {
          'zoom': 14,
          'center': new google.maps.LatLng(59.327585, 18.064957),
          'mapTypeId': google.maps.MapTypeId.ROADMAP
        });

        
                             <% for( int i = 0; i<vars.size(); i++) { String item = vars.get(i); %>
                              <%=item %>                              	
                          	<% } %>
      
     /*   marker1 = new google.maps.Marker({
            map: map,
            position: new google.maps.LatLng(65, -10),
            draggable: true,
            title: 'Drag me!'
          });*/
        
       
      }
      
      google.maps.event.addDomListener(window, 'load', init);
    </script>
  </head>
  <body>
    <h1>Visar <%=vars.size()%> hållplatser</h1>
    <div id="map"></div>
  </body>
</html>