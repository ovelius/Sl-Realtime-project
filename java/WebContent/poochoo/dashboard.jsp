<%@ page language="java"  import="se.locutus.util.*,se.locutus.servlets.Fetcher, se.poochoo.Statistics,java.util.*" contentType="text/html; charset=ISO-8859-1"
    pageEncoding="ISO-8859-1"%>
<%
if (request.getSession().getAttribute(Constants.SESSION_ATTR) == null) {
  response.sendRedirect("./login.jsp");
  return;
}
int cutoff = request.getParameter("cutoff") == null ? 2 : Integer.valueOf(request.getParameter("cutoff"));
Debug debug = Fetcher.injector.getInstance(Debug.class);
String debugParameter = request.getParameter("debug"); 
if (debugParameter != null) {
 if (debugParameter.equals("on")) {
   Debug.enable();
 } else {
   Debug.disable();
 }
 return;
}
Map<String, Map<String, Integer>> data = Statistics.getAll();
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
  var uri = "/M?p="+encodeURIComponent(p)+"&"+encodeURIComponent(value)+"="+encodeURIComponent(val); 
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
<h1>SL Realtime DashBoard (cutoff: <%=cutoff%>)</h1>
<table id="box-table-a">
<tr><th>File:line</th><th>Stack sample</th></tr>
<%
Map<String, String> exceptions = ExceptionTracker.getStatistics();
for(String k : exceptions.keySet()) { %>
  <tr><td><%=k%></td><td><%=exceptions.get(k)%></td></tr>
<% } %>
</table>
<% 
for(String key : data.keySet()) {
  Map<String, Integer> values = data.get(key);
  if(values.size() == 0 ) continue;
%>
  <table id="box-table-a">
  <tr><th>Component</th><th><a href="./logs.jsp?<%=debug.isLogging(key) ? "remove" : "add"%>=<%=key%>" target="content"><%=key%></a></th></tr>
  <% for(String subkey : values.keySet()) {
     if (values.get(subkey) < cutoff) {
       continue;
     }
     String value = subkey;
     if (value.contains("$")) {
       value = value.split("\\$")[1];
     }
  %>
    <tr>
      <td><a target="_blank" href="https://github.com/ovelius/Sl-Realtime-project/search?q=<%=value%>&type=Code"><%=value%></a></td>
      <td><%=values.get(subkey)%></td>
    </tr>
  <% } %>
  </table><% } %>
</body>
</html>