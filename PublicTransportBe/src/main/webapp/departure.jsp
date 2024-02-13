<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib uri="http://java.sun.com/jsp/jstl/core" prefix="c" %>
<%@ page import="se.locutus.proto.Ng, java.util.Arrays, java.util.List" %>

<html>
    <head>
        <title>Hello Page</title>
		<style>
		.box-table-a th{font-size: 13px;font-weight: normal;background: #B9C9FE;border-top: 4px solid #AABCFE;border-bottom: 1px solid white;color: #039;padding: 8px;}
		.box-table-a{float:left;font-family:"Lucida Sans Unicode", "Lucida Grande", Sans-Serif;font-size:12px;width:480px;text-align:left;border-collapse:collapse;margin:20px;}
		.box-table-a th{font-size:13px;font-weight:normal;background:#b9c9fe;border-top:4px solid #aabcfe;border-bottom:1px solid #fff;color:#039;padding:8px;}
		.box-table-a td{background:#e8edff;border-bottom:1px solid #fff;color:#669;border-top:1px solid transparent;padding:8px;}
		.box-table-a tr:hover td{background:#d0dafd;color:#339;}
		</style>
    </head>
    <body>
    <h2>Tracking ${departure}</h2>

	<div id="map" style="height:400px;width:800px">Test</div>

	<script>
	let map;

	function initMap() {
	  const myLatLng = { lat: ${stops.get(0).getLat()}, lng: ${stops.get(0).getLng()} };
	  map = new google.maps.Map(document.getElementById("map"), {
		zoom: 10,
		center: myLatLng,
	  });

	 <c:forEach var="stop" items="${stops}">
	   new google.maps.Marker({
		position: {lat: ${stop.getLat()}, lng: ${stop.getLng()} },
		map,
		label: "${stop.getName()}",
		title: "${stop.getName()}",
	  });
	 </c:forEach>
	}

    function zoomAndCenter(lat, lng) {
	  map.setCenter(
		new google.maps.LatLng(lat, lng)
	  );
	  map.setZoom(11);
	}

	window.initMap = initMap;
	</script>


    <h2>All stops</h2>

	<table class="box-table-a">
	<tr>
	 <th>Sid</th><th>Stop</th><th>Location</th>
	 </tr>
	 <c:forEach var="stop" items="${stops}">
	 <tr>
	  <td><a href="./stops?stopId=${stop.getSid()}">${stop.getSid()}</a></td>
	  <td>${stop.getName()}</td>
	  <td><a href="#" onclick="zoomAndCenter(${stop.getLat()}, ${stop.getLng()});">${stop.getLat()} - ${stop.getLng()}</a></td>
	 </tr>
	 </c:forEach>
	</tr>
    </table>

	<script
      src="https://maps.googleapis.com/maps/api/js?key=AIzaSyA1ugo9kYHfFPDpy6zz6c2kTfKcqMzhfa8&callback=initMap&v=weekly"
      defer
    ></script>

    </body>
</html>