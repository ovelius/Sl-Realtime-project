<%@ page language="java"  import="se.locutus.util.*,se.locutus.servlets.Fetcher,se.locutus.connection.*, java.util.*" contentType="text/html; charset=ISO-8859-1"
    pageEncoding="ISO-8859-1"%>
<%
if (request.getSession().getAttribute(Constants.SESSION_ATTR) == null) {
  response.sendRedirect("./login.jsp");
  return;
}
Map<String, TreeMap<String,String>> data = Debug.getAllStats(request);

TreeMap<String,String> stat = new TreeMap<String,String>();
HTTPSConnection.getStatistics(stat, request);
data.put(HTTPSConnection.class.getName(),stat);

stat = new TreeMap<String,String>();
DepartureStatistics.getStatistics(stat, request);
data.put(DepartureStatistics.class.getName(),stat);

TreeMap<String, String> caching = data.get("se.locutus.util.Stat");
TreeMap<String, String> ram = data.get("se.locutus.util.MemStatRPC");
TreeMap<String,String> connection = data.get("se.locutus.connection.ConnectionManager");
%>
<!DOCTYPE html PUBLIC "-//W3C//DTD HTML 4.01 Transitional//EN" "http://www.w3.org/TR/html4/loose.dtd">
<html>
<head>
<meta http-equiv="Content-Type" content="text/html; charset=ISO-8859-1">
<title>SL Realtime Dashboard</title>
<script type="text/javascript" src="https://ajax.googleapis.com/ajax/libs/jquery/1.7.2/jquery.min.js"></script>
<script type="text/javascript" src="https://www.google.com/jsapi"></script>
<script type="text/javascript" src="graphs.js"></script>
<script>
  google.load('visualization', '1.0', {'packages':['corechart']});
  google.setOnLoadCallback(drawCharts);

  function drawCharts() {
    cachingChart();
    var ram_data = [['Used RAM', <%=ram.get("Used RAM")%>],
                    ['Free RAM', <%=ram.get("Free RAM")%>]];
    var swap_data = [['Used SWAP', <%=ram.get("Used SWAP")%>],
                    ['Free SWAP', <%=ram.get("Free SWAP")%>]];
    memChart(ram_data, 'ram', 'RAM');
    memChart(swap_data, 'swap', 'SWAP');
    connectionChart();

    var minuteData = [];
    <% 
	    int minute = 1;
	    Iterator<Entry<Double>> it = se.locutus.util.Stat.getMinutelyStat().getIterator();
	    while (it.hasNext()) {
	      Entry<Double> entry = it.next();
    %>
    minuteData.push([<%=minute++%>, <%=entry.count%>,
                     <%=entry.value%>, '<%=entry.event%>']); <%}%>
    responseChart(minuteData, 'responseMinute', 
    		          'Server response time by minute');
    var hourData = [];
    <% 
      int hour = 1;
      it = se.locutus.util.Stat.getHourlyStat().getIterator();
      while (it.hasNext()) { 
        Entry<Double> entry = it.next();
    %>
    hourData.push([<%=hour++%>, <%=entry.count%>, <%=entry.value%>,
                   '<%=entry.event%>']); <%}%>
    responseChart(hourData, 'responseHour', 
                  'Server response time by hour');

    var connectionData = [];
    <% 
    minute = 1;
    it = se.locutus.connection.DocumentManager.getInstance().getConnectionStats().getIterator();
    while (it.hasNext()) {
      Entry<Double> entry = it.next();
    %>
    connectionData.push([<%=minute++%>, <%=entry.count%>, <%=entry.value%>, 
                         '<%=entry.event%>']); <%}%>
    responseChart(connectionData, 'responseTrafiklab', 
                  'api.trafiklab.se response time by minute');
  }

  function cachingChart() {
    var data = new google.visualization.DataTable();
    data.addColumn('string', 'Request type');
    data.addColumn('number', 'Request count');
    data.addRows([
      ['CacheHit', <%=caching.get("CacheHit")%>],
      ['CacheMiss', <%=caching.get("CacheMiss")%>],
      ['ThreadWait', <%=caching.get("ThreadWait")%>]
    ]);
    var options = {'title':'Requests served form the cache',
                   'width':400,
                   'height':300};
    var chart = new google.visualization.PieChart(
        document.getElementById('caching'));
    chart.draw(data, options);
  }
  function connectionChart() {
    var data = new google.visualization.DataTable();
    data.addColumn('string', 'Connections');
    data.addColumn('number', 'Count');
    data.addRows([
      ['CreatedConnections', <%=connection.get("CreatedConnections")%>],
      ['ReusedConnections', <%=connection.get("ReusedConnections")%>]
    ]);
    var options = {'title':'Requests by connection type',
                   'width':400,
                   'height':300};
    var chart = new google.visualization.PieChart(document.getElementById('connection'));
    chart.draw(data, options);
  }

  function memChart(chart_data, id, title) {
    var data = new google.visualization.DataTable();
    data.addColumn('string', '');
    data.addColumn('number', 'MB');
    data.addRows(chart_data);
    var options = {'title':title,
                   'width':400,
                   'height':300};
    var chart = new google.visualization.PieChart(document.getElementById(id));
    chart.draw(data, options);
  }
</script>
</head>
<body>
  <h1>SL Realtime GraphBoard</h1>
  <div id="responseMinute" style="width: 100%; height: 240px;"></div>
  <div id="responseTrafiklab" style="width: 100%; height: 240px;"></div>
  <div id="responseHour" style="width: 100%; height: 240px;"></div>
  <table>
    <tr>
      <td><div id="caching"></div></td>
      <td><div id="connection"></div></td>
    </tr>
    <tr>
      <td><div id="ram"></div></td>
      <td><div id="swap"></div></td>
    </tr>
  </table>
</body>
</html>