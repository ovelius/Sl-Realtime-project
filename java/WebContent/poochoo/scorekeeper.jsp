<%@ page language="java"  import="se.locutus.util.*,se.poochoo.*,se.locutus.servlets.Fetcher,se.locutus.connection.*, java.util.*" contentType="text/html; charset=ISO-8859-1"
    pageEncoding="ISO-8859-1"%>
<%
if (request.getSession().getAttribute(Constants.SESSION_ATTR) == null) {
  response.sendRedirect("./login.jsp");
  return;
}

if (request.getMethod() == "POST") {
  for (String param : request.getParameterMap().keySet()) {
    if (param.equals("score")) continue;
    VariableValues.Variable type = VariableValues.Variable.valueOf(param);
    Integer value = Integer.parseInt(request.getParameter(param));
    VariableValues.setScoreForType(type, value);
  }
}
%>
<!DOCTYPE html PUBLIC "-//W3C//DTD HTML 4.01 Transitional//EN" "http://www.w3.org/TR/html4/loose.dtd">
<html>
<head>
<meta http-equiv="Content-Type" content="text/html; charset=ISO-8859-1">
<title>SL Realtime Scoreboard</title>
<style>
#box-table-a th{font-size: 13px;font-weight: normal;background: #B9C9FE;border-top: 4px solid #AABCFE;border-bottom: 1px solid white;color: #039;padding: 8px;}
#box-table-a{float:left;font-family:"Lucida Sans Unicode", "Lucida Grande", Sans-Serif;font-size:12px;width:100%;text-align:left;border-collapse:collapse;margin:20px;}
#box-table-a th{font-size:13px;font-weight:normal;background:#b9c9fe;border-top:4px solid #aabcfe;border-bottom:1px solid #fff;color:#039;padding:8px;}
#box-table-a td{background:#e8edff;border-bottom:1px solid #fff;color:#669;border-top:1px solid transparent;padding:8px;}
#box-table-a tr:hover td{background:#d0dafd;color:#339;}
</style>
<script type="text/javascript" src="https://ajax.googleapis.com/ajax/libs/jquery/1.7.2/jquery.min.js"></script>
<script>

</script>
</head>
<body>
<h1>SL Realtime Scoreboard</h1>
<input type="submit" />
<table id="box-table-a">
<form method="post">
<tr><th>ScoreType</th><th>Value</th><th>Description</th></tr>
<%
  HashMap<VariableValues.Variable, Integer> scoreValues = VariableValues.getScoreValues();
for(VariableValues.Variable key : scoreValues.keySet()) {
%>
 
   <tr>
     <td><%=key%></td>
     <td><input name="<%=key%>" value="<%=scoreValues.get(key)%>" /></td>
     <td><%=key.COMMENT%></td>
   </tr>
 <%}%>
 </table>
 <input type="submit" />
 </form>
</body>
</html>