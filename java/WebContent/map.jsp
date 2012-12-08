<%@ page language="java" contentType="text/html; UTF-8" import="se.locutus.db.*, java.util.*"
    pageEncoding="UTF-8"%>
    
    
<% 
ArrayList<String>  vars = PositionCache.getPopularity();  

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

        var data = new Array([
                              <% for( int i = 0; i<vars.size(); i++) { String item = vars.get(i); %>
                              <%=item %>
                              	<% if(i != vars.size()-1) { %>, <%} %>
                          	<% } %>
                          	]);
      
        
        for (var i = 0; i < data[0].length; i++){ 
      	  
      	    var ob = data[0][i];
			//alert( ob.ne);
        	var bounds = new google.maps.LatLngBounds(ob.ne,ob.sw);
        
        	 var rectangle = new google.maps.Rectangle({
          	bounds: bounds,
          	map: map,
          	fillColor: "#ff0000",
          	fillOpacity: ob.op,
          	strokeWeight: 0
        	});
        }
      }
      
      google.maps.event.addDomListener(window, 'load', init);
    </script>
  </head>
  <body>
    <h1>Aktiva områden i trafiken just nu</h1>
    <div id="map"></div>
  </body>
</html>