<%@ page import="se.locutus.StatsKt,java.util.Map" %>
<%@ taglib uri="http://java.sun.com/jsp/jstl/core" prefix="c" %>

<!DOCTYPE html PUBLIC "-//W3C//DTD HTML 4.01 Transitional//EN" "http://www.w3.org/TR/html4/loose.dtd">
<html>
	<head>
		<meta http-equiv="Content-Type" content="text/html; charset=ISO-8859-1">
		<title>SL Realtime Dashboard</title>
		<script type="text/javascript" src="https://www.google.com/jsapi"></script>
		<script>
		  google.load('visualization', '1.0', {'packages':['corechart']});
		  google.setOnLoadCallback(drawCharts);

		  function drawCharts() {
			  var data = [];
			  <c:forEach items="${hourSamples}" var="hour" varStatus="index">
				 <c:choose><c:when test="${index.index == 0}">data.push([new Date(${hour.getStartHour().toEpochMilli()}), ${hour.getRequests()}, ${hour.getLatencyMs() / hour.getRequests()}]);</c:when>
			    <c:otherwise>data.push([new Date(${hour.getStartHour().toEpochMilli()}), ${hour.getRequests()}, ${hour.getLatencyMs()}]);</c:otherwise>
				</c:choose>
			</c:forEach>

			responseChart(data, 'responseHour', "Response time by hour");
		  }

		  function responseChart(chart_data, id, title) {
			var data = new google.visualization.DataTable();
			for (var i in chart_data) {
			  if (chart_data[i][3] == 'null') {
				chart_data[i][3] = null;
			  }
			}
			data.addColumn('datetime', 'time');
			data.addColumn('number', 'Requests');
			data.addColumn('number', 'Average response time');
			data.addRows(chart_data);

			new google.visualization.AreaChart(document.getElementById(id)).
			   draw(data, {vAxes: {0: {logScale: false, title: 'Request count', viewWindowMode:'explicit', viewWindow:{min:0}},
								   1: {logScale: false, title: 'Avg(ms)',  viewWindowMode:'explicit', viewWindow:{min:0}}},
						   hAxis: {title: "Time ago"},
						   title: title,
						   displayAnnotations: true,
						   series: { 0: {targetAxisIndex: 0},
									 1: {targetAxisIndex: 1},
									 2: {targetAxisIndex: 1}}});
		  }
		</script>
		<style>
		#box-table-a th{font-size: 13px;font-weight: normal;background: #B9C9FE;border-top: 4px solid #AABCFE;border-bottom: 1px solid white;color: #039;padding: 8px;}
		#box-table-a{float:left;font-family:"Lucida Sans Unicode", "Lucida Grande", Sans-Serif;font-size:12px;width:480px;text-align:left;border-collapse:collapse;margin:20px;}
		#box-table-a th{font-size:13px;font-weight:normal;background:#b9c9fe;border-top:4px solid #aabcfe;border-bottom:1px solid #fff;color:#039;padding:8px;}
		#box-table-a td{background:#e8edff;border-bottom:1px solid #fff;color:#669;border-top:1px solid transparent;padding:8px;}
		#box-table-a tr:hover td{background:#d0dafd;color:#339;}
		</style>
	</head>
<body>

<h1>Statistics</h1>

<div id="responseHour" style="width: 100%; height: 240px;"></div>

<h2>Requests by hour versions</h2>
<table id="box-table-a">
   <tr>
     <th>Time</th>
	 <th>Count</th>
	 <th>latencyMs</th>
	 <th>minMs</th>
	 <th>maxMs</th>
   </tr>
	<c:forEach items="${hourSamples}" var="hour" varStatus="index">
	   <tr>
		 <td>${hour.getStartHour()}</td>
		 <td>${hour.getRequests()}</td>
		 <c:choose>
			<c:when test="${index.index == 0}">
				<td>${hour.getLatencyMs() / hour.getRequests()}</td>
			</c:when>
			<c:otherwise>
				<td>${hour.getLatencyMs()}</td>
			</c:otherwise>
		 </c:choose>
		 <td>${hour.getMinMs()}</td>
		 <td>${hour.getMaxMs()}</td>
	   </tr>
	</c:forEach>
</table>

<h2>Api versions</h2>
<table id="box-table-a">
   <tr>
     <th>Api version</th>
	 <th>Count</th>
   </tr>
	<c:forEach items="${clientApiVersions}" var="entry">
	   <tr>
		 <td>${entry.key}</td>
		 <td>${entry.value}</td>
	   </tr>
	</c:forEach>
</table>


<h2>Stop popularity map</h2>
<table id="box-table-a">
   <tr>
     <th>Stop</th>
	 <th>Loads</th>
   </tr>
	<c:forEach items="${popularStops}" var="entry">
	   <tr>
		 <td><a href="./stops?stopId=${entry.key.getSid()}">${entry.key.getName()}</a></td>
		 <td>${entry.value}</td>
	   </tr>
	</c:forEach>
</table>

<div>
	<h2>Class stats</h2>
	<%
	Map<String, Map<String, Integer>> klassStats = StatsKt.partitionStatsByClass();
	for(String klassKey : klassStats.keySet()) { %>
	<table id="box-table-a">
		<tr>
		  <th colspan="2"><%=klassKey%></th>
		</tr>

		<%
		Map<String, Integer> stats = klassStats.get(klassKey);
		for(String k : stats.keySet()) { %>
			<tr><td><%=k%></td><td><%=stats.get(k)%></td></tr>
		<% } %>
	</table>
	<% } %>
</div>

<h2>Exceptions</h2>

<table id="box-table-a">
   <tr>
     <th>Class/line</th>
	 <th>Count</th>
	 <th>Example</th>
   </tr>
	<%
	Map<String, Integer> eStats = StatsKt.getAllExceptions();
	Map<String, String> examples = StatsKt.getExceptionSamplesAsString();
	for(String k : eStats.keySet()) { %>
			<tr>
			  <td><%=k%></td><td><%=eStats.get(k)%></td>
			  <td><%=examples.get(k)%></td>
			</tr>
	<% } %>
</table>

</body>
</html>