<%@ page language="java"  import="se.locutus.util.*,se.locutus.servlets.Fetcher,se.locutus.connection.*, java.util.*" contentType="text/html; charset=ISO-8859-1"
    pageEncoding="ISO-8859-1"%>
<%
if (request.getSession().getAttribute(Constants.SESSION_ATTR) == null) {
  response.sendRedirect("./login.jsp");
  return;
}
if( request.getParameter("debug") != null) {
	if( request.getParameter("debug").equals("on"))
		Debug.enable();
	else
		Debug.disable();
	return;
}
Map<String, TreeMap<String,String>> data = Debug.getAllStats(request);

TreeMap<String,String> stat = new TreeMap<String,String>();
HTTPSConnection.getStatistics(stat, request);
data.put(HTTPSConnection.class.getName(),stat);

stat = new TreeMap<String,String>();
DepartureStatistics.getStatistics(stat, request);
data.put(DepartureStatistics.class.getName(),stat);


int offsetKB = request.getParameter("logtail") != null ? Integer.parseInt(request.getParameter("logtail")) : 1; 
stat = new TreeMap<String,String>();
Stat.getTailLog(stat,offsetKB);
data.put("LogTail",stat);

%>       
<!DOCTYPE html PUBLIC "-//W3C//DTD HTML 4.01 Transitional//EN" "http://www.w3.org/TR/html4/loose.dtd">
<html>
<head>
<meta http-equiv="Content-Type" content="text/html; charset=ISO-8859-1">
<title>SL Realtime Dashboard</title>
<style>
#box-table-a th{font-size: 13px;font-weight: normal;background: #B9C9FE;border-top: 4px solid #AABCFE;border-bottom: 1px solid white;color: #039;padding: 8px;}
#box-table-a{float:left;font-family:"Lucida Sans Unicode", "Lucida Grande", Sans-Serif;font-size:12px;width:480px;text-align:left;border-collapse:collapse;margin:20px;}
#box-table-a th{font-size:13px;font-weight:normal;background:#b9c9fe;border-top:4px solid #aabcfe;border-bottom:1px solid #fff;color:#039;padding:8px;}
#box-table-a td{background:#e8edff;border-bottom:1px solid #fff;color:#669;border-top:1px solid transparent;padding:8px;}
#box-table-a tr:hover td{background:#d0dafd;color:#339;}
</style>
<script type="text/javascript" src="https://ajax.googleapis.com/ajax/libs/jquery/1.7.2/jquery.min.js"></script>
<script>
function update(value) {
	var p = prompt("Enter security code", "");
	var val = $('#'+value).val();
	var uri = "./M?p="+encodeURIComponent(p)+"&"+encodeURIComponent(value)+"="+encodeURIComponent(val); 
	$.get(uri, function(data) {
		if(data == "OK") {
			location.reload();
		} else {
			alert(data);	
		}
	});
}
</script>
</head>
<body>
<h1>SL Realtime DashBoard</h1>
<% 
for(String key : data.keySet()) {
	Map<String,String> values = data.get(key);
	if(values.size() == 0 ) continue;
%>
	<table id="box-table-a">
	<tr><th>Component</th><th><%=key%></th></tr>
	<%  if(values != null) { for(String v : values.keySet()) { 
		if(v.startsWith("_cmd")) {%>
		<tr><td><%=v.substring(4)%></td><td><input id="<%=v.substring(4)%>" value ="<%=values.get(v)%>"/><input type="button" onclick="update('<%=v.substring(4)%>')" /></td></tr>
		<%} else {%><tr><td><%=v%></td><td><%=values.get(v)%></td></tr><% } %>
	<%} %></table><% } }%>
</body>
</html>