<%@ page language="java"  import="java.io.File,  se.locutus.db.*, se.locutus.util.Constants, se.poochoo.proto.Messages,se.poochoo.*,se.locutus.servlets.Fetcher,se.locutus.connection.*, java.util.*" contentType="text/html; charset=ISO-8859-1"
    pageEncoding="UTF-8"%>
<%
if (request.getSession().getAttribute(Constants.SESSION_ATTR) == null) {
  response.sendRedirect("./login.jsp");
  return;
}
PositionQuery positionQuery = Fetcher.injector.getInstance(PositionQuery.class);
List<PositionMapping> list = null;
PositionMapping stop = null;
List<String> departures = null;
if (request.getParameter("q") != null) {
  String q = request.getParameter("q");
  if (q.matches("\\d+")) {
    stop = positionQuery.getAndVerifyMapping(Long.valueOf(q));
  } else {
    list = positionQuery.searchStopsByName(q, 10);
  }
}
if (request.getParameter("sid") != null) {
  stop = positionQuery.getAndVerifyMapping(Long.valueOf(request.getParameter("sid")));
}
if (stop != null) {
  departures = stop.getDepartures();
}
if (stop != null && request.getParameter("clearTrafficType") != null) {
  stop.setTrafficTypeWriteThrough(0, false);
}
if (stop != null && request.getParameter("clearDepartures") != null) {
  stop.deleteAllDepartures();
}
if (stop != null && request.getParameter("toSid") != null) {
  boolean metro = "on".equals(request.getParameter("metro"));
  if ("remove".equals(request.getParameter("toSid"))) {
    StopDataDedup.getInstance().remove(stop.getSid(), metro);
  } else {
    Long toSid = Long.valueOf(request.getParameter("toSid"));
    StopDataDedup.getInstance().add(stop.getSid(), metro, toSid);
  }
}

Map<String, Long> allDedupData = null;
if (stop == null) {
  allDedupData = StopDataDedup.getInstance().getAll();
}

Long metroMapped = null;
Long departureMapped = null;
if (stop != null) {
  metroMapped = StopDataDedup.getInstance().getMapping(stop.getSid(), true);
  departureMapped = StopDataDedup.getInstance().getMapping(stop.getSid(), false);
}
%>
<!DOCTYPE html PUBLIC "-//W3C//DTD HTML 4.01 Transitional//EN" "http://www.w3.org/TR/html4/loose.dtd">
<html>
<head>
<meta http-equiv="Content-Type" content="text/html; charset=ISO-8859-1">
<title>SL Realtime Stop Debug</title>
<style>
#box-table-a th{font-size: 13px;font-weight: normal;background: #B9C9FE;border-top: 4px solid #AABCFE;border-bottom: 1px solid white;color: #039;padding: 8px;}
#box-table-a{float:left;font-family:"Lucida Sans Unicode", "Lucida Grande", Sans-Serif;font-size:12px;width:480px;text-align:left;border-collapse:collapse;margin:20px;}
#box-table-a th{font-size:13px;font-weight:normal;background:#b9c9fe;border-top:4px solid #aabcfe;border-bottom:1px solid #fff;color:#039;padding:8px;}
#box-table-a td{background:#e8edff;border-bottom:1px solid #fff;color:#669;border-top:1px solid transparent;padding:8px;}
#box-table-a tr:hover td{background:#d0dafd;color:#339;}
#map{width: 60%; height: 500px; float: right;}
</style>
<script type="text/javascript" src="https://ajax.googleapis.com/ajax/libs/jquery/1.7.2/jquery.min.js"></script>
<script type="text/javascript" src="http://maps.google.com/maps/api/js?sensor=false"></script>
<script type="text/javascript">
var map;
function init(lat, lng) {
  map = new google.maps.Map(document.getElementById('map'), {
      'zoom': 11,
      'center': new google.maps.LatLng(lat, lng),
      'mapTypeId': google.maps.MapTypeId.ROADMAP
  });
}
function boxRectangle(box, fillColor) {
  var bounds = box.split("|");
  if (!map) { 
    init(bounds[0], bounds[1]);
  }
  var rectangle = new google.maps.Rectangle({
      strokeColor: '#FF0000',
      strokeOpacity: 0.8,
      strokeWeight: 1,
      fillColor: fillColor,
      fillOpacity: 0.20,
      map: map,
      bounds: new google.maps.LatLngBounds(
          new google.maps.LatLng(bounds[0], bounds[1]),
          new google.maps.LatLng(bounds[2], bounds[3]))
  });
  return rectangle;
}
function addStopMarker(lat, lng, name, smallBox, largeBox) {
  if (!map) { 
    init(lat, lng);
  }
  var marker = new google.maps.Marker({
    map: map,
    position: new google.maps.LatLng(lat, lng)
    });
}
function redirWithConfirm(name, value) {
  var r = confirm("Continue?");
  if (r) {
    var location = document.location.href;
    window.location = location + "&" + name + "=" + value;
  }
  return false;
}
</script>
</head>
<body>
<h1>Stop debug</h1>
<form method="get">
  <input name="q" />
  <input type="submit" />
</form>
<% if (list != null) { %>
<h2>Search results</h2>
  <% for (PositionMapping mapping : list) { %>
  <p><a href="?sid=<%=mapping.getSid()%>"><%=mapping.getSpecificName()%></a></p>
  <% } %>
<% } %>

<% if (allDedupData != null) { %>
<h2>All stop dedup data</h2>
<table id="box-table-a">
<%for (Map.Entry<String, Long> entry : allDedupData.entrySet())  { %>
  <tr>
    <th><%=entry.getKey()%></th>
    <td><%=entry.getValue()%></td>
  <tr>
<%} %>
</table>
<% } %>

<% if (stop != null)  { %>
<h2>Stop information</h2>
<script type="text/javascript">
function showOnMap() {
  addStopMarker(
      <%=stop.getLat()%>,
      <%=stop.getLng()%>,
      '<%=stop.getName()%>',
      '<%=stop.getSmallbox()%>',
      '<%=stop.getLargebox()%>');
}
</script>
<table id="box-table-a">
  <tr>
   <th>Id</th><td><a href="?sid=<%=stop.getSid()%>"><%=stop.getSid()%></a></td>
  </tr>
  <tr>
   <th>Aliases</th>
     <td>
       Departure: <a href="?sid=<%=departureMapped%>"><%=departureMapped%></a>
       (<a href="?toSid=remove&sid=<%=stop.getSid()%>">remove</a>)<br/>
       Metro: <a href="?sid=<%=metroMapped%>"><%=metroMapped%></a>
       (<a href="?metro=on&toSid=remove&sid=<%=stop.getSid()%>">remove</a>)<br/>
     </td>
  </tr>
  <tr>
   <th>Name</th><td><%=stop.getName()%></td>
  </tr>
  <tr>
   <th>SpecificName</th><td><%=stop.getSpecificName()%></td>
  </tr>
  <tr>
   <th>Location</th><td>
     <a href="#" onclick="showOnMap()"><%=stop.getLat()%> <%=stop.getLng()%></a></td>
  </tr>
  <tr>
   <th>SmallBox</th>
   <td>
     <a href="#" onclick="boxRectangle('<%=stop.getSmallbox()%>', '#FF0000');"><%=stop.getSmallbox()%></a>
   </td>
  </tr>
  <tr>
   <th>LargeBox</th>
   <td>
     <a href="#" onclick="boxRectangle('<%=stop.getLargebox()%>', '#00FF00');"><%=stop.getLargebox()%></a>
   </td>
  </tr>
  <tr>
    <th>Traffic types</th>
    <td><%=stop.getTrafficTypes()%>
      <div class="hovershow">
      <% for (TrafficTypes.TrafficType type : TrafficTypes.TrafficType.values())  { %>
       <%=type%>:<%=stop.hasTrafficType(type)%><br/>
      <% } %>
      </div>
    </td>
    <td>
     <a href="#" onclick="return redirWithConfirm('clearTrafficType', 'y')">Reset</a>
    </td>
  </tr>
  <tr>
   <th>Departure count</th>
   <td><%=stop.getDepartureCount()%></td>
   <td>
     <a href="#" onclick="return redirWithConfirm('clearDepartures', 'y')">Clear</a>
   </td>
  </tr>
  <tr>
   <th>Stored departures</th><td>
     <a href="#" onclick="return $('#departures').toggle();">Show</a>
     <div id="departures" style="display:none">
       <% for (String dep : departures) { %>
       <%=dep%><br/>
       <% } %>
     </div>
   </td>
  </tr>
</table>
<h2>Create alias</h2>
<form method="get">
<input type="hidden" name="sid" value="<%=stop.getSid()%>" />
<table id="box-table-a">
  <tr>
    <th>To Sid</th><td><input name="toSid" /></td>
    <th>Metro?</th><td><input type="checkbox" name="metro" /></td>
  </tr>
</table>
<input type="submit"/>
</form>
<div id="map"></div>
<% } %>
</body>
</html>