<%@ page language="java" contentType="text/html; UTF-8" import="se.locutus.db.*, java.util.*, se.locutus.servlets.Fetcher, com.google.gson.Gson;"
    pageEncoding="UTF-8"%>
<%
  HashMap<TrafficTypes.TrafficType, ArrayList<String>> stops = null;//Fetcher.injector.getInstance(PositionQuery.class).getDeviationMarkerMap();
%>
<!DOCTYPE>
<html>
  <head>
    <meta http-equiv="content-type" content="text/html; charset=utf-8" />
    <title>Trafikläget just nu</title>
    <style type="text/css">
      #map {
        width: 100%;
        height: 100%;
      }
    </style>
    <script type="text/javascript" src="http://maps.google.com/maps/api/js?sensor=false"></script>
    <script type="text/javascript">
      var alertIcon = "http://maps.google.com/mapfiles/kml/shapes/caution.png";
      var okIcon = "http://maps.google.com/mapfiles/kml/paddle/grn-circle.png";
      var warningIcon = "http://maps.google.com/mapfiles/kml/paddle/ylw-circle.png";
      var map;
      var infowindow = new google.maps.InfoWindow();
      <% for (Map.Entry<TrafficTypes.TrafficType, ArrayList<String>> entry : stops.entrySet()) { %>
      var data<%=entry.getKey()%> = <%= entry.getValue() %>;
      <% } %>
      var systemTime = <%= System.currentTimeMillis() %>.0;
      var markers = {};

      function init() {
        map = new google.maps.Map(document.getElementById('map'), {
          'zoom': 11,
          'center': new google.maps.LatLng(59.327585, 18.064957),
          'mapTypeId': google.maps.MapTypeId.ROADMAP
        });
        if (dataBUS) {
          for (var i = 0; i < dataBUS.length; ++i) {
            markerForItem(dataBUS[i]);
          }
        }
      }

      function markerForItem(item) {
        marker = markers[item.sid];
        if (!marker) {
          marker = new google.maps.Marker({
              map: map,
              position: new google.maps.LatLng(item.lat, item.lng),
              icon: friendlyFormatIcon(item.deviation)
          });
        }
        markerInfoTip(item, marker);
      }

      function markerInfoTip(item, marker) {
        google.maps.event.addListener(marker, 'click', function() {
          infowindow.setContent(buildToolTip(item));
          infowindow.open(map, marker);
        });
      }

      function buildToolTip(item) {
        return "<div>" +
               "  <h3>" + item.specificName + "</h3>" +
               "  <p><b>Förseningar i genomsnitt just nu: </b>" + friendlyFormat(item.deviation) + "</p>" +
               "  <p><b>Senast uppdaterad: </b>" + friendlyFormat(systemTime - item.timestamp) + " sedan</p>" +
               "</div>";
      }

      function friendlyFormatIcon(ms) {
        s = ms / 1000;
        if (s > 300) {
          return alertIcon;
        }
        if (s > 180) {
          return warningIcon;
        }
        return okIcon;
      }

      function friendlyFormat(ms) {
        s = ms / 1000;
        if (s > 60) {
          return parseFloat(s/60).toFixed(2) + " minuter";
        } else {
          return parseFloat(s).toFixed(2) + " sekunder";
        }
      }
      google.maps.event.addDomListener(window, 'load', init);
    </script>
  </head>
  <body>
    <h1>Trafikläget just nu</h1>
    <div id="map"></div>
  </body>
</html>