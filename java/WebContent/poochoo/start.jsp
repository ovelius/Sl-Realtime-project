<%@ page import="se.locutus.util.*, java.util.*, se.poochoo.*" language="java" contentType="text/html; charset=ISO-8859-1"
    pageEncoding="ISO-8859-1"%>
<% 
if (request.getSession().getAttribute(Constants.SESSION_ATTR) == null) {
  response.sendRedirect("./login.jsp");
  return;
}
List<String> debugFiles = UserFeedbackHandler.listAllFeedbackFiles();
%>
<!DOCTYPE html PUBLIC "-//W3C//DTD HTML 4.01 Transitional//EN" "http://www.w3.org/TR/html4/loose.dtd">
<html>
<head>
<script type="text/javascript" src="https://ajax.googleapis.com/ajax/libs/jquery/1.7.2/jquery.min.js"></script>
<script type="text/javascript" src="https://www.google.com/jsapi"></script>
<script type="text/javascript" src="graphs.js"></script>
<script type="text/javascript">
  google.load('visualization', '1.0', {'packages':['corechart']});
  google.setOnLoadCallback(drawCharts);
  function drawCharts() {
	    var minuteData = [];
	    <% 
	        int minute = 1;
	        Iterator<Entry<Double>> it = se.locutus.util.Stat.getPooChooStats().getIterator();
	        while (it.hasNext()) {
	          Entry<Double> entry = it.next();
	    %>
	    minuteData.push([<%=minute++%>, <%=entry.count%>,
	                     <%=entry.value%>, '<%=entry.event%>']); <%}%>
	    responseChart(minuteData, 'responseMinute', 
	                      'Poo choo SmartRequestHandler response time by minute');
  }
</script>
</head>
<body>
<iframe width="420" height="315" src="//www.youtube.com/embed/OelTJ5iJpvo" frameborder="0">
</iframe>
<h1>Poo choo graph</h1>
  <div id="responseMinute" style="width: 100%; height: 240px;"></div>
<h1>Recent user feedback reports</h1>
  <table id="box-table-a">
  <tr><th>Name</th><th>Debug</th></tr>
  <%
  for (String file : debugFiles) {
  %>
  <tr>
    <td><%=file%></td>
    <td><a href="./requestdebug.jsp?file=./<%=UserFeedbackHandler.FEEDBACK_DIR + "/" + file%>">Debug query</a><br/></td>
  </tr>
  <%
  }
  %>
  </table>
</body>
</html>