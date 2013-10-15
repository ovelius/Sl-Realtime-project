<%@ page language="java"  import="se.locutus.db.*, se.locutus.util.*, se.poochoo.*,se.locutus.servlets.Fetcher,se.locutus.connection.*, java.util.*" contentType="text/html; charset=ISO-8859-1"
    pageEncoding="ISO-8859-1"%>
<%
if (request.getSession().getAttribute(Constants.SESSION_ATTR) == null) {
  response.sendRedirect("./login.jsp");
  return;
}

if (request.getMethod() == "POST") {
  for (String param : request.getParameterMap().keySet()) {
    KeyValueStorage.getInstance().storeInDatabase(param, request.getParameter(param));
  }
}
Map<String, String> allSettings = KeyValueStorage.getInstance().getAll(null);
%>
<!DOCTYPE html PUBLIC "-//W3C//DTD HTML 4.01 Transitional//EN" "http://www.w3.org/TR/html4/loose.dtd">
<html>
<head>
<meta http-equiv="Content-Type" content="text/html; charset=ISO-8859-1">
<title>SL Realtime Settings</title>
<style>
#box-table-a th{font-size: 13px;font-weight: normal;background: #B9C9FE;border-top: 4px solid #AABCFE;border-bottom: 1px solid white;color: #039;padding: 8px;}
#box-table-a{float:left;font-family:"Lucida Sans Unicode", "Lucida Grande", Sans-Serif;font-size:12px;width:100%;text-align:left;border-collapse:collapse;margin:20px;}
#box-table-a th{font-size:13px;font-weight:normal;background:#b9c9fe;border-top:4px solid #aabcfe;border-bottom:1px solid #fff;color:#039;padding:8px;}
#box-table-a td{background:#e8edff;border-bottom:1px solid #fff;color:#669;border-top:1px solid transparent;padding:8px;}
#box-table-a tr:hover td{background:#d0dafd;color:#339;}
</style>
</head>
<body>
<h1>Poo Choo Settings</h1>
<form method="post">
<input type="submit" />
<table id="box-table-a">
<tr><th>Key</th><th>Value</th></tr>
  <%for(String key: allSettings.keySet()) {%>
  <tr>
    <td><%=key%></td>
    <td><input name="<%=key%>" value="<%=allSettings.get(key)%>" /></td>
  </tr>
   <%}%>
 </table>
</form>
</body>
</html>