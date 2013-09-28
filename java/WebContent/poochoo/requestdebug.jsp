<%@ page language="java"  import="java.io.*, se.poochoo.proto.Messages,se.poochoo.*,se.locutus.servlets.Fetcher,se.locutus.connection.*, java.util.*" contentType="text/html; charset=ISO-8859-1"
    pageEncoding="UTF-8"%>
<%
Messages.UserFeedbackData feedbackData = null;
Messages.SmartRequest debugRequest = null;
Messages.SmartResponse debugResponse = null;

BucketSaver<Messages.SmartRequest, Messages.SmartResponse> requestReponseSave =
    SmartRequestHandler.getRequestReponseSave();

if (request.getParameter("file") != null) {
  File file = new File(request.getParameter("file"));
  Messages.UserFeedbackRequest feedbackRequest =
      Messages.UserFeedbackRequest.parseFrom(new FileInputStream(file));
  debugRequest = feedbackRequest.getRequest();
  debugResponse = feedbackRequest.getResponse();
  feedbackData = feedbackRequest.getFeedBackData();
} else if (request.getParameter("requestProto") != null) {
  Messages.SmartRequest.Builder requestBuilder = Messages.SmartRequest.newBuilder(); 
  com.google.protobuf.TextFormat.merge(request.getParameter("requestProto"), requestBuilder);
  debugRequest = requestBuilder.build();
  debugResponse = SmartRequestHandler.getInstance().handle(debugRequest);
} else if (request.getParameter("i") != null) {
  int index = Integer.parseInt(request.getParameter("i"));
  debugRequest = requestReponseSave.getFirst(index);
  debugResponse = requestReponseSave.getSecond(index);
}

// Mock a query.
if (debugRequest == null) {
debugRequest = Messages.SmartRequest.newBuilder()
    .setRequestHeader(Messages.SmartRequestHeader.getDefaultInstance())
    .setDeviceData(Messages.SelectionDeviceData.newBuilder()
        .setPosition(Messages.SelectionDeviceData.Position.newBuilder()
            .setLat(59.2972972972973)
            .setLng(17.92684949030423)
            .setAccuracy(2000))
        .build())
    .build();
}

if (debugResponse == null) {
debugResponse = Messages.SmartResponse.newBuilder()
    .addStopScore(Messages.StopScore.newBuilder()
        .setSid(1002)
        .setPosition(Messages.SelectionDeviceData.Position.newBuilder()
            .setLat(59.327585)
            .setLng(18.064957))
        .setStopName("Nybroplan")
        .setScore(-142)
        .addScoreByItem(Messages.ScoreItem.newBuilder()
            .setScoreType(Messages.ScoreItem.ScoreType.DISTANCE)
            .setScore(-142)))
    .addListData(Messages.SmartListData.newBuilder()
        .setSelector(Messages.DataSelector.newBuilder()
            .setSid(1002))
        .setDisplayItem(Messages.ListItem.newBuilder()
            .setDepartureName("ooga")
            .setDepartureTime("22:22")
            .setScore(Messages.Score.newBuilder().setScore(199))))
    .build();
}

boolean hasDebug = debugRequest.hasDebug() && debugRequest.getDebug(); 
Messages.SelectionDeviceData.Position origin = debugRequest.getDeviceData().getPosition();
%>
<!DOCTYPE>
<html>
  <head>
    <meta http-equiv="content-type" content="text/html; charset=utf-8" />
    <title>Debug</title>
    <style type="text/css">
      #map {
        width: 60%;
        height: 100%;
        float: right;
      }
    </style>
    <style type="text/css">
      .proto {
        width: 100%;
        display: block;
      }
    </style>
    <script type="text/javascript" src="http://maps.google.com/maps/api/js?sensor=false"></script>
    <script type="text/javascript">
      var stopIcon = "http://maps.google.com/mapfiles/ms/icons/blue-dot.png";
      var alertIcon = "http://maps.google.com/mapfiles/kml/shapes/caution.png";
      var okIcon = "http://maps.google.com/mapfiles/kml/paddle/grn-circle.png";
      var warningIcon = "http://maps.google.com/mapfiles/kml/paddle/ylw-circle.png";
      var map;
      var infowindow = new google.maps.InfoWindow();
      var systemTime = <%= System.currentTimeMillis() %>.0;
      var originMarker;
      var stopPool = {};

      function init() {
        map = new google.maps.Map(document.getElementById('map'), {
          'zoom': 11,
          'center': new google.maps.LatLng(59.327585, 18.064957),
          'mapTypeId': google.maps.MapTypeId.ROADMAP
        });
        addOriginMarker();
        placeMarkersForStops();
        populateStopsWithListData();
      }

      function addOriginMarker() {
        originMarker = new google.maps.Marker({
              map: map,
              position: new google.maps.LatLng(<%=origin.getLat()%>, <%=origin.getLng()%>)
              //icon: okIcon
          });
        var circle = new google.maps.Circle({
          map: map,
          radius: <%=origin.getAccuracy()%>,
          fillColor: '#0000AA'
        });
        circle.bindTo('center', originMarker, 'position');
        markerInfoTip(originMarker, buildOriginToolTip());
      }

      function markerInfoTip(marker, content) {
        google.maps.event.addListener(marker, 'click', function() {
          infowindow.setContent(content);
          infowindow.open(map, marker);
        });
      }

      function buildOriginToolTip() {
        return "<div>" +
               "  <h3>User position</h3>" +
               "  <p><b>Lat:</b><%=origin.getLat()%></p>" +
               "  <p><b>Lng:</b><%=origin.getLng()%></p>" +
               "  <p><b>Accuracy:</b><%=origin.getAccuracy()%></p>" +
               "</div>";
      }

      function buildStopToolTip(stopItem) {
          return "<div>" +
                 "  <h3>" + stopItem.stopName + "</h3>" +
                 "  <p><b>Score:</b>" + stopItem.score+ "</p>" +
                 "</div>";
      }

      function buildDepartureTable(departures) {
        var rows = "<tr><th>Time</th><th>Departure</th><th>Score</th></tr>";
        for (i in departures) {
          var departure = departures[i];
          rows += "<tr><td>" + departure.time + "</td>" + 
                  "<td>" + departure.departure + "</td>" +
                  "<td>" + departure.score + "</td></tr>";
        }
        return "<table>" + rows + "</table>";
      }

      function buildLoadedStopToolTip(stopItem, departures) {
          return "<div>" +
                 "  <h3>" + stopItem.stopName + "</h3>" +
                 "  <p><b>Score:</b>" + stopItem.score+ "</p>" +
                 buildDepartureTable(departures) +
                 "</div>";
      }

      function placeStopMarker(stopItem, content) {
        var marker = new google.maps.Marker({
            map: map,
            position: new google.maps.LatLng(stopItem.lat, stopItem.lng),
            icon: stopIcon
        });
        markerInfoTip(marker, buildStopToolTip(stopItem));
        return marker;
      }

      function placeMarkersForStops() {
        <% for (Messages.StopScore stopScore : debugResponse.getStopScoreList()) {
          Messages.SelectionDeviceData.Position position = stopScore.getPosition(); %>
          var stopItem = {
              lat:<%=position.getLat()%>,
              lng:<%=position.getLng()%>,
              score:<%=stopScore.getScore()%>,
              stopName:'<%=stopScore.getStopName()%>'};
          stopItem.marker = placeStopMarker(stopItem);
          stopPool[<%=stopScore.getSid()%>] = stopItem;
        <% } %>
      }

      function populateStopsWithListData() {
        var stopDepartureTable = {};
        <% for (Messages.SmartListData listData : debugResponse.getListDataList()) {
            Messages.ListItem listItem = listData.getDisplayItem();
            Messages.DataSelector selector = listData.getSelector(); %>
            if (!stopDepartureTable[<%=selector.getSid()%>]) {
              stopDepartureTable[<%=selector.getSid()%>] = new Array();
            }
            stopDepartureTable[<%=selector.getSid()%>].push({
                departure: '<%=listItem.getDepartureName()%>',
                time: '<%=listItem.getDepartureTime()%>',
                score: <%=listItem.getScore().getScore()%>,
            });
          <% } %>
        for (key in stopDepartureTable) {
          stopPool[key].marker.setIcon('http://maps.google.com/mapfiles/ms/icons/green-dot.png');
          markerInfoTip(stopPool[key].marker,
              buildLoadedStopToolTip(stopPool[key], stopDepartureTable[key]));
        }
      }
      google.maps.event.addDomListener(window, 'load', init);
    </script>
  </head>
  <body> 
    <h1>Debugging query</h1>
    <div style="float:left; width: 30%">
      <% if (feedbackData != null) { %>
      <b>User feedback</b>
      <p><%=feedbackData%></p>
      <% } %>
      <b>Request</b>
      <div id="warning"><%=hasDebug ? "" : "This request was not executed in debug mode, information is limited. Please add 'debug: true'"%></div>
      <form method="post">
        <textarea name="requestProto" cols="300" rows="15" class="proto"><%=com.google.protobuf.TextFormat.printToString(debugRequest)%></textarea>
        <input type="submit" value="Send modified request"/>
      </form>
      <b>Response</b> 
      <pre class="proto"><%=debugResponse.toString()%></pre> 
    </div>
    <div id="map"></div>
  </body>
</html>