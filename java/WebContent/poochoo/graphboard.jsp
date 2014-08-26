<%@ page language="java"  import="se.locutus.util.*, se.poochoo.Statistics, com.google.common.collect.ImmutableList, se.locutus.GenericDataLoadingCache, se.locutus.servlets.Fetcher, se.poochoo.fetchchain.LoadTimeReporterFunction, java.util.*" contentType="text/html; charset=ISO-8859-1"
    pageEncoding="ISO-8859-1"%>
<%
if (request.getSession().getAttribute(Constants.SESSION_ATTR) == null) {
  response.sendRedirect("./login.jsp");
  return;
}
LoadTimeReporterFunction loadTimes = Fetcher.injector.getInstance(LoadTimeReporterFunction.class);
//Map<String, TreeMap<String,String>> data = Debug.getAllStats(request);


//TreeMap<String, String> caching = Fetcher.injector.getInstance(MemStatRPC.class).getStatistics(map, request, write).get("se.locutus.util.Stat");
//TreeMap<String, String> ram = data.get("se.locutus.util.MemStatRPC");
//TreeMap<String,String> connection = data.get("se.locutus.connection.ConnectionManager");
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
    var ram_data = [['Used RAM', <%= 0%>],
                    ['Free RAM', <%= 0%>]];
    var swap_data = [['Used SWAP', <%=0%>],
                    ['Free SWAP', <%=0%>]];
    memChart(ram_data, 'ram', 'RAM');
    memChart(swap_data, 'swap', 'SWAP');
    connectionChart();

    var minuteData = [];
    <% 
	    int minute = 1;
	    Iterator<Entry<Double>> it = loadTimes.getMinuteSamples().getIterator();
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
      it =  loadTimes.getHourSamples().getIterator();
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
    // FIXME.
    it = ImmutableList.<Entry<Double>>of().iterator();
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
      ['CacheHit', <%= Statistics.get(GenericDataLoadingCache.class, "CacheHit")%>],
      ['CacheMiss', <%=Statistics.get(GenericDataLoadingCache.class, "CacheMiss")%>],
      ['ThreadWait', <%=Statistics.get(GenericDataLoadingCache.class, "CacheFilledAfterLockWait")%>]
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
      ['CreatedConnections', <%= 0%>],
      ['ReusedConnections', <%= 0%>]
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