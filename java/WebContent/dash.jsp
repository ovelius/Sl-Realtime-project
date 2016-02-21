<%@ page language="java"  import="se.poochoo.*,se.locutus.servlets.Fetcher, se.poochoo.proto.Messages.*,  java.util.*" contentType="text/html; charset=ISO-8859-1"
    pageEncoding="ISO-8859-1"%>
<%
SmartResponseProvider handler = Fetcher.injector.getInstance(SmartResponseProvider.class);
SmartResponse smartResponse = (SmartResponse) handler.get();

Set<ListItem.TrafficType> types = new HashSet<ListItem.TrafficType>();
for (ListItem.TrafficType trafficType : ListItem.TrafficType.values()) {
  types.add(trafficType);	
}

String[] trafficTypes = request.getParameterValues("trafficTypes");
if (trafficTypes != null) {
  types.clear();
  for (String s : trafficTypes) {
    types.add(ListItem.TrafficType.valueOf(s));
  }
}
%>
<!DOCTYPE html PUBLIC "-//W3C//DTD HTML 4.01 Transitional//EN" "http://www.w3.org/TR/html4/loose.dtd">
<html>
<head>
<meta http-equiv="Content-Type" content="text/html; charset=ISO-8859-1">
<title>Insert title here</title>
</head>
<body>

<% if (smartResponse.getListDataList().isEmpty())  { %>

<form method="GET">
  <table>
    <tr><th>Lat</th><td><input name="lat" value="59.327585"/></td></tr>
    <tr><th>Long</th><td><input name="lng" value="18.064957"/></td></tr>
    <tr><th colspan="2">AND/OR</th>      
    <tr><th>Free search</th><td><input name="q" value=""/></td></tr>
  </table>
  <input type="submit" />
</form>

<%  } else { %>
<table>
  <tr>
    <th>Stop</th>
    <th>Name</th>
    <th>Color</th>		
    <th>Time</th>
  </tr>
<%
for (SmartListData data : smartResponse.getListDataList()) {
  ListItem item = data.getDisplayItem();
  if (!types.contains(item.getTrafficType())) {
    continue;
  }
  String color = String.format("#%06X", (0xFFFFFF & item.getDepartureColor()));
%>
  <tr>
    <td><%=item.getStopName()%></td>
    <td><%=item.getDepartureName()%></td>
    <td style="background-color:<%=color%>"></td>		
    <td><%=item.getDepartureTime()%></td>
  </tr>
<% } %>

</table>
<% } %>

</body>
</html>