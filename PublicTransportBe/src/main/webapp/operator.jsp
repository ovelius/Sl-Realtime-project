<%@ page import="se.locutus.StatsKt,java.util.Map" %>
<%@ taglib uri="http://java.sun.com/jsp/jstl/core" prefix="c" %>

<!DOCTYPE html PUBLIC "-//W3C//DTD HTML 4.01 Transitional//EN" "http://www.w3.org/TR/html4/loose.dtd">
<html>
	<head>
		<meta http-equiv="Content-Type" content="text/html; charset=ISO-8859-1">
		<title>SL Realtime Dashboard</title>
		<style>
		.box-table-a th{font-size: 13px;font-weight: normal;background: #B9C9FE;border-top: 4px solid #AABCFE;border-bottom: 1px solid white;color: #039;padding: 8px;}
		.box-table-a{float:left;font-family:"Lucida Sans Unicode", "Lucida Grande", Sans-Serif;font-size:12px;width:480px;text-align:left;border-collapse:collapse;margin:20px;}
		.box-table-a th{font-size:13px;font-weight:normal;background:#b9c9fe;border-top:4px solid #aabcfe;border-bottom:1px solid #fff;color:#039;padding:8px;}
		.box-table-a td{background:#e8edff;border-bottom:1px solid #fff;color:#669;border-top:1px solid transparent;padding:8px;}
		.box-table-a tr:hover td{background:#d0dafd;color:#339;}
		</style>
	</head>
<body>
<div style="display:grid">

<c:forEach var="type" items="${operatorData}">
<h2>Operator '${type.key}' configuration 	  <img id="${type.key}_img" alt="Logo" /></h2>

<form action="./operators" method="post">
  <label for="fname">Icon URL:</label>
  <input type="hidden" name="operatorName" value="${type.key}">
  <input type="text" id="${type.key}_url" name="operatorUrl" value="">
  <input type="submit" value="Submit">
</form>

<table class="box-table-a" id="${type.key}_colors"></table>

</c:forEach>

	<script>
	function toColor(num) {
		num >>>= 0;
		var b = num & 0xFF,
			g = (num & 0xFF00) >>> 8,
			r = (num & 0xFF0000) >>> 16,
			a = (num & 0xFF000000) >>> 24;
		return "rgba(" + [r, g, b, a].join(",") + ")";
	}
	function colorChange(input) {
		if (input.value != 0) {
			var color = toColor(input.value);
   		    input.style = "background-color: " + color;
		}
	}
	function inputKey(operator, key) {
		return operator + '_' + key
	}
	function newColorForm(operator, key, color, hiddenKey = true) {
		var base = '<form action="./operators" method="post">' +
		       '<label for="operatorKey">Color:</label>' +
		       '<input type="hidden" name="operatorName" value="'+operator+'">'+
			   '<input type="'+ (hiddenKey ? 'hidden' : 'text') + '" name="departureKey" value="'+key+'">' +
			   '<input type="text" id="'+inputKey(operator, key)+'" name="departureColor" onchange="colorChange(this)" value="'+color+'">'+
			   '<input type="submit" value="Submit"></form>';
		return '<td style="white-space:nowrap">' + base + '</td>';
	}

	function newStringReplaceForm(operator, key, currentValue) {
		var base = '<form action="./operators" method="post">' +
		       '<label for="operatorKey">Remove strings from departures:</label>' +
		       '<input type="hidden" name="operatorName" value="'+operator+'">'+
			   '<input type="hidden" name="departureKey" value="'+key+'">' +
			   '<input type="text" name="departureNameReplace" value="'+currentValue+'">'+
			   '<input type="submit" value="Submit"></form>';
		return '<td style="white-space:nowrap">' + base + '</td>';
	}

	<c:forEach var="type" items="${operatorData}">
	  var ${type.key} = ${type.value};
	  if (${type.key}.hasOwnProperty("faviconBytesPng")) {
	    document.getElementById('${type.key}_img').src="data:image/png;base64, " + ${type.key}.faviconBytesPng;
	  }
	  document.getElementById('${type.key}_url').value =  ${type.key}.faviconUrl;
	  ${type.key}.faviconBytesPng = ".";

	  for (item in ${type.key}.departureMetadata) {
		  var color = 0;
		  var data = ${type.key}.departureMetadata[item]
		  if (data.hasOwnProperty("color")) {
			  color = data.color;
		  }
		  var stringReplace = ""
		  if (data.hasOwnProperty("removeStringInDepartureName")) {
			  stringReplace = data.removeStringInDepartureName;
		  }
		  var newRow = "<tr><th colspan='2'>" + item + "</th></tr>";

		  var newItem = newColorForm("${type.key}", item, color);
		  var stringReplaceForm = newStringReplaceForm("${type.key}", item, stringReplace);

		  var settingsRow = "<tr>" + newItem + stringReplaceForm + "</tr>";

		  document.getElementById('${type.key}_colors').innerHTML = document.getElementById('${type.key}_colors').innerHTML + newRow + settingsRow;
		  colorChange(document.getElementById(inputKey("${type.key}", item)));
	  }
      var newItem = newColorForm("${type.key}", "?", color, false);
	  document.getElementById('${type.key}_colors').innerHTML = document.getElementById('${type.key}_colors').innerHTML + newItem;
	</c:forEach>
	</script>

</div>
</body>
</html>