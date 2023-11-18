<%@ page import="se.locutus.StatsKt,java.util.Map" %>
<%@ taglib uri="http://java.sun.com/jsp/jstl/core" prefix="c" %>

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
	</head>
<body>
<h1>Operators configured</h1>
<table>
  <c:forEach var="type" items="${operatorData}">
   <tr>
    <th align="left">
	  <img id="${type.key}_img" alt="Red dot" />${type.key}
	</th>
	<td id="${type.key}_td" style="max-width:200px">${type.value}</td>
   </tr>
  </c:forEach>
</table>

	<script>
	<c:forEach var="type" items="${operatorData}">
	  var ${type.key} = ${type.value};
	  if (${type.key}.hasOwnProperty("faviconBytesPng")) {
	    document.getElementById('${type.key}_img').src="data:image/png;base64, " + ${type.key}.faviconBytesPng;
	  }
	  ${type.key}.faviconBytesPng = ".";
	  document.getElementById('${type.key}_td').innerHTML = JSON.stringify(${type.key});
	</c:forEach>
	</script>

<h1>Operators NOT configured</h1>
<table>
  <c:forEach var="op" items="${unconfigured}">
   <tr>
    <th align="left">
	  ${op}
	</th>
	<td>
	  <form action="./operators">
		  <label for="fname">Icon URL:</label>
		  <input type="hidden" name="operatorName" value="${op}">
		  <input type="text" name="operatorUrl" value="">
		  <input type="submit" value="Submit">
      </form>
	</td>
   </tr>
  </c:forEach>
</table>

</body>
</html>