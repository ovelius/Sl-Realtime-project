<%@ page import="se.locutus.util.*, java.util.concurrent.atomic.AtomicInteger, java.util.*, se.poochoo.*" language="java" contentType="text/html; charset=ISO-8859-1"
    pageEncoding="ISO-8859-1"%>
<% 
if (request.getSession().getAttribute(Constants.SESSION_ATTR) == null) {
  response.sendRedirect("./login.jsp");
  return;
}
int kB = request.getParameter("kB") == null ? 5 : Integer.valueOf(request.getParameter("kB"));
String add = request.getParameter("add");
String remove = request.getParameter("remove");
if (add != null) {
  Debug.debugOnly.add(add);
  if ("on".equals(request.getParameter("global"))) {
    Debug.enable();
  } else {
    Debug.disable();
  }
}
if (remove != null) {
  Debug.debugOnly.remove(remove);
}
HashMap<String, String> logMap = new HashMap<String, String>();
Stat.getTailLog(logMap, kB);
%>
<!DOCTYPE html PUBLIC "-//W3C//DTD HTML 4.01 Transitional//EN" "http://www.w3.org/TR/html4/loose.dtd">
<html>
<head>
<style>
#box-table-a th{font-size: 13px;font-weight: normal;background: #B9C9FE;border-top: 4px solid #AABCFE;border-bottom: 1px solid white;color: #039;padding: 8px;}
#box-table-a{float:left;font-family:"Lucida Sans Unicode", "Lucida Grande", Sans-Serif;font-size:12px;width:100%;text-align:left;border-collapse:collapse;margin:20px;}
#box-table-a th{font-size:13px;font-weight:normal;background:#b9c9fe;border-top:4px solid #aabcfe;border-bottom:1px solid #fff;color:#039;padding:8px;}
#box-table-a td{background:#e8edff;border-bottom:1px solid #fff;color:#669;border-top:1px solid transparent;padding:8px;}
#box-table-a tr:hover td{background:#d0dafd;color:#339;}
</style>
</head>
<body>
<h1>Poo choo logged classes</h1>
<table id="box-table-a">
<%for (String className : Debug.debugOnly)  { %>
  <tr>
    <th><a href="?remove=<%=className%>"><%=className%></a></th>
  <tr>
<%} %>
</table>
<form method="get" />
  <input name="add" value="" />
  <input type="checkbox" name="global" value="on" <%=Debug.isOn() ? "checked" : "" %>> Global logging 
  <input type="submit" value="Add" />
</form>
<h1>Poo choo logtail</h1>
<pre>
<%for (Map.Entry<String, String> entry : logMap.entrySet())  { %>
<%=entry.getValue()%>
<%} %>
</pre>
</body>
</html>