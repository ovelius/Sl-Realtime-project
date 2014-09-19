<%@ page language="java"  import="se.locutus.db.*, com.google.common.collect.ImmutableSetMultimap, com.google.common.base.Strings, se.locutus.util.*, se.poochoo.*, java.sql.*, se.locutus.servlets.Fetcher, java.util.*" contentType="text/html; charset=ISO-8859-1"
    pageEncoding="ISO-8859-1"%>
<%
if (request.getSession().getAttribute(Constants.SESSION_ATTR) == null) {
  response.sendRedirect("./login.jsp");
  return;
}

ImmutableSetMultimap.Builder<Integer, Object> builder = ImmutableSetMultimap.builder();
Connection connection = Fetcher.injector.getInstance(Connection.class);
int rows = 0;
if (request.getMethod() == "POST") {
  String update = request.getParameter("update");
  String query = request.getParameter("query");
  if (!Strings.isNullOrEmpty(update)) {
    rows = connection.createStatement().executeUpdate(update);
  }
  if (!Strings.isNullOrEmpty(query)) {
    ResultSet results = connection.createStatement().executeQuery(query);
    int columnCount = results.getMetaData().getColumnCount();
    while (results.next()) {
      for (int i = 1; i < columnCount + 1; i++) {
        Object data = results.getObject(i);
        if (data != null) {
          builder.put(i, data);
        }
      }
    }
  }
  connection.close();
}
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
<h1>SQL access</h1>
<form method="post">
 Update: <input name="update" /> <br>
 Query: <input name="query" value="show tables" />
 <input type="submit" />
</form>

<h1>Updates rows: <%=rows %></h1>

<pre>
<%=builder.build() %>
</pre>
</body>
</html>