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
    <h2>Stop  ${stop.getName()} ${stop.getSid()}</h2>

	<!-- https://console.cloud.google.com/apis/credentials/key/8e621922-6f32-495a-94bb-e19f7fd625a2?project=slrealtime -->
	<iframe
	  width="800"
	  height="600"
	  style="border:0"
	  loading="lazy"
	  allowfullscreen
	  referrerpolicy="no-referrer-when-downgrade"
	  src="https://www.google.com/maps/embed/v1/place?key=AIzaSyA1ugo9kYHfFPDpy6zz6c2kTfKcqMzhfa8
		&zoom=12&q=${stop.getLat()},${stop.getLng()}">
	</iframe>


    <h2>All departures</h2>


	<table class="box-table-a">
	<%
	for (Ng.NgTrafficType type : Arrays.asList(se.locutus.proto.Ng.NgTrafficType.values())) {
		request.setAttribute("trafficType", type);
	%>
	<tr>
	 <th><%=type%></th>
	 <td>
	    <c:forEach var="departure" items="${allDepartures.getData().getDepartureDataList()}">
		  <c:if test="${trafficType == departure.getTrafficType()}">
		   <p>
		    <a href="./departure?departure=${departure.getCanonicalName()}">${departure.getCanonicalName()}</a>
		    - <a href="./operators?operatorName=${departure.getOperator()}">${departure.getOperator()}</a>
		   </p>
		  </c:if>
		</c:forEach>
	 </td>
	</tr>
	<%}%>
    </table>

    <h2>Raw json</h2>
	<textArea rows=100 cols=300>${rawData}</textArea>

    <h2>Time table</h2>
	<table class="box-table-a">
	<tr>
	 <th>Type</th><th>LineNumber</th><th>Destination</th><th>Minutes</th><th>DirectionFlag</th><th>DepartureTime</th><th>RealtimeDepartureTime</th><th>LineId</th>
	</tr>
	<c:forEach var="d" items="${allRealtimeData.getData().getDepartures()}">
      <tr>
	   <td>${d.getTrafficType()}</td><td>${d.getLineNumber()}</td>
	   <td>${d.getDestination()}</td><td>${d.computeMinuteString(clock)}</td>
	   <td>${d.getDirectionFlag()}</td><td>${d.getDepartureTime()}</td>
	   <td>${d.getRealtimeDeparture()}</td><td>${d.getLineId()}</td>
	  </tr>
	</c:forEach>
    </table>


    </body>
</html>