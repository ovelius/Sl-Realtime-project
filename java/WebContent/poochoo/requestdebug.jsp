<%@ page language="java"  import="java.io.*,se.locutus.db.*, se.locutus.util.Constants, se.poochoo.proto.Messages,se.poochoo.*,se.locutus.servlets.Fetcher, java.util.*" contentType="text/html; charset=ISO-8859-1"
    pageEncoding="UTF-8"%>
<%
if (request.getSession().getAttribute(Constants.SESSION_ATTR) == null) {
  response.sendRedirect("./login.jsp");
  return; 
}
PositionQuery positionQuery = Fetcher.injector.getInstance(PositionQuery.class);
Messages.UserFeedbackData feedbackData = null;
Messages.SmartRequest debugRequest = null;
Messages.SmartResponse debugResponse = null;

BucketSaver<Messages.SmartRequest, Messages.SmartResponse> requestReponseSave =
    SmartRequestHandler.getRequestReponseSave();

if (request.getParameter("requestProto") != null) {
  Messages.SmartRequest.Builder requestBuilder = Messages.SmartRequest.newBuilder(); 
  com.google.protobuf.TextFormat.merge(request.getParameter("requestProto"), requestBuilder);
  requestBuilder.getRequestHeaderBuilder().setClientId(Messages.SmartRequestHeader.ClientId.WEB_DEBUG);
  debugRequest = requestBuilder.build();
  debugResponse = Fetcher.injector.getInstance(SmartRequestHandler.class).handle(debugRequest);
} else if (request.getParameter("file") != null) {
  File file = new File(request.getParameter("file"));
  Messages.UserFeedbackRequest feedbackRequest =
      Messages.UserFeedbackRequest.parseFrom(new FileInputStream(file));
  debugRequest = feedbackRequest.getRequest();
  debugResponse = feedbackRequest.getResponse();
  feedbackData = feedbackRequest.getFeedBackData();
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
            .setStopName("Nybroplan")
            .setDepartureName("ooga")
            .setDepartureTime("22:22")
            .setScore(Messages.Score.newBuilder().setScore(199))))
    .build();
}

boolean hasDebug = debugRequest.hasDebug() && debugRequest.getDebug(); 
Messages.SelectionDeviceData.Position origin = debugRequest.getDeviceData().getPosition();
Messages.SelectionDeviceData.Position secondary = null;
Messages.SelectionDeviceData.Position extraPosition = null;
if (debugRequest.getDeviceData().getPreviousPositionCount() > 0) {
  secondary = debugRequest.getDeviceData().getPreviousPosition(0);
  extraPosition = PositionExtractor.fromRequest(debugRequest);
}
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
      .proto {
        width: 100%;
        display: block;
      }
      .hovershow {
        display: none;
        position: absolute;
        border: 1px solid black;
        background-color: white;
      }
      a:hover + .hovershow {
        display: block;
      }
    </style>
    <script type="text/javascript" src="https://ajax.googleapis.com/ajax/libs/jquery/1.7.2/jquery.min.js"></script>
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
        addPositionMarker(
            <%=origin.getLat()%>,
            <%=origin.getLng()%>,
            <%=origin.getAccuracy()%>,
            "User most recent position");
        <% if (secondary != null) { %>
        addPositionMarker(
                <%=secondary.getLat()%>,
                <%=secondary.getLng()%>,
                <%=secondary.getAccuracy()%>,
                "User previous position");
        <%}%>
        <% if (extraPosition != null && !extraPosition.equals(origin)) { %>
        addPositionMarker(
                <%=extraPosition.getLat()%>,
                <%=extraPosition.getLng()%>,
                <%=extraPosition.getAccuracy()%>,
                "User extrapolated position");
        <%}%>
        placeMarkersForStops();
        populateStopsWithListData();
      }

      function showStop(id) {
        var stop = stopPool[id];
        infowindow.setContent(stop.content);
        infowindow.open(map, stop.marker);
      }
      function addPositionMarker(lat, lng, acc, name) {
        originMarker = new google.maps.Marker({
              map: map,
              position: new google.maps.LatLng(lat, lng)
              //icon: okIcon
          });
        var circle = new google.maps.Circle({
          map: map,
          radius: acc,
          fillColor: '#0000AA'
        });
        circle.bindTo('center', originMarker, 'position');
        markerInfoTip(originMarker, buildOriginToolTip(name, lat, lng));
      }

      function markerInfoTip(marker, content) {
        google.maps.event.addListener(marker, 'click', function() {
          infowindow.setContent(content);
          infowindow.open(map, marker);
        });
      }

      function buildOriginToolTip(name, lat, lng) {
        return "<div>" +
               "  <h3>" + name + "</h3>" +
               "  <p><b>Lat:</b>" + lat + "</p>" +
               "  <p><b>Lng:</b>" + lng + "</p>" +
               "  <p><b>Accuracy:</b><%=origin.getAccuracy()%></p>" +
               "</div>";
      }

	 function buildScoreTypes(stopItem) {
	   var html = "";
	   for (var i in stopItem.scores) {
         html += "<p>" + stopItem.scores[i] + "</p>"
       }
       return html;
	 }
	 
     function buildStopToolTip(stopItem) {
          return "<div>" +
                 "  <h3>" + stopItem.stopName + "</h3>" +
                 "  <p><b>Score:</b>" + stopItem.score+ "</p>" +
                 buildScoreTypes(stopItem) + 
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
                 buildScoreTypes(stopItem) +
                 buildDepartureTable(departures) +
                 "</div>";
      }

      function placeStopMarker(stopItem, content) {
        var marker = new google.maps.Marker({
            map: map,
            position: new google.maps.LatLng(stopItem.lat, stopItem.lng),
            icon: stopIcon
        });
        stopItem.content = buildStopToolTip(stopItem);
        markerInfoTip(marker, stopItem.content);
        if (stopItem.loaded) {
          marker.setIcon('http://maps.google.com/mapfiles/ms/icons/green-dot.png');
          marker.setZIndex(google.maps.Marker.MAX_ZINDEX + 1);
        }
        return marker;
      }

      function placeMarkersForStops() {
        <% for (Messages.StopScore stopScore : debugResponse.getStopScoreList()) {
          Messages.SelectionDeviceData.Position position = stopScore.getPosition(); %>
          var stopItem = {
              loaded: <%=stopScore.getLoaded()%>,
              lat:<%=position.getLat()%>,
              lng:<%=position.getLng()%>,
              score:<%=stopScore.getScore()%>,
              stopName:'<%=stopScore.getStopName()%>'};
          stopItem.scores = []
          <% for (Messages.ScoreItem item : stopScore.getScoreByItemList())  { %>
            stopItem.scores.push('<%=item.getScoreType()%> = <%=item.getScore()%>');
          <% } %>
          stopItem.marker = placeStopMarker(stopItem);
          stopPool[<%=stopScore.getSid()%>] = stopItem;
        <% } %>
      }

      function populateStopsWithListData() {
        var stopDepartureTable = {};
        <% for (Messages.SmartListData listData : debugResponse.getListDataList()) {
            Messages.ListItem listItem = listData.getDisplayItem();
            Messages.DataSelector selector = listData.getSelector();%>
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
          stopPool[key].marker.setZIndex(google.maps.Marker.MAX_ZINDEX + 1);
          stopPool[key].content = buildLoadedStopToolTip(stopPool[key], stopDepartureTable[key]);
          markerInfoTip(stopPool[key].marker, stopPool[key].content);
        }
      }
      google.maps.event.addDomListener(window, 'load', init);
    </script>
  </head>
  <body> 
    <h1>Debugging query</h1>
    <div style="float:left; width: 30%">
      <% if (feedbackData != null) { %>
      <h3>User feedback</h3>
      <p><%=feedbackData.getMessage()%></p>
      <% } %>
      <h3>Request</h3>
      <div id="warning"><%=hasDebug ? "" : "This request was not executed in debug mode, information is limited. Please add 'debug: true'"%></div>
      <form method="post">
        <textarea name="requestProto" cols="300" rows="15" class="proto"><%=com.google.protobuf.TextFormat.printToString(debugRequest)%></textarea>
        <input type="submit" value="Send modified request"/>
      </form>
      <h3>User visible list items</h3>
      <table>
        <tr>
          <th>Stop name</th>
          <th>Departure time</th>
          <th>Departure name</th>
          <th>List score</th>
          <th>Assessment</th>
        </tr>
      <%
        for (Messages.SmartListData listData : debugResponse.getListDataList()) { 
             Messages.ListItem item = listData.getDisplayItem();
             Messages.DataSelector selector = listData.getSelector();
             PositionMapping mapping = positionQuery.getAndVerifyMapping(selector.getSid());
      %>
           <tr>
             <td>
               <a href="#" onclick="showStop(<%=selector.getSid()%>)"><%=item.getStopName()%></a>
               (<a href="./stopdebug.jsp?sid=<%=selector.getSid()%>">debug</a>)
               <pre class="hovershow">
<%=mapping%>
Metro: <%=mapping.hasTrafficType(TrafficTypes.TrafficType.METRO)%>
Train: <%=mapping.hasTrafficType(TrafficTypes.TrafficType.TRAIN)%>
Tram: <%=mapping.hasTrafficType(TrafficTypes.TrafficType.TRAM)%>
Bus: <%=mapping.hasTrafficType(TrafficTypes.TrafficType.BUS)%>
               </pre>
             </td>
             <td><%=item.getDepartureTime()%></td>
             <td>
               <a href="#"><%=item.getDepartureName()%></a>
               <pre class="hovershow"><%=selector%></pre>
             </td>
             <td>
               <a href="#"><%=item.getScore().getScore()%></a>
               <pre class="hovershow"><%=item.getScore()%></pre>
             </td>
             <td>
               <%=item.getProximityAssessment()%>
             </td>
           </tr>
      <% } %>
      </table> 
    </div>
    <div id="map"></div>
  </body>
</html>