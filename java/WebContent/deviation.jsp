<%@ page language="java"  import="se.locutus.util.*,se.locutus.servlets.Fetcher, se.locutus.db.*,  java.util.*" contentType="text/html; charset=ISO-8859-1"
    pageEncoding="ISO-8859-1"%>
<%
DepartureStatistics stat = Fetcher.injector.getInstance(DepartureStatistics.class);

%>       
<!DOCTYPE html PUBLIC "-//W3C//DTD HTML 4.01 Transitional//EN" "http://www.w3.org/TR/html4/loose.dtd">
<html>
<head>
<meta http-equiv="Content-Type" content="text/html; charset=ISO-8859-1">
<title>SL Realtime Deviation</title>
<style>
#box-table-a th{font-size: 13px;font-weight: normal;background: #B9C9FE;border-top: 4px solid #AABCFE;border-bottom: 1px solid white;color: #039;padding: 8px;}
#box-table-a{float:left;font-family:"Lucida Sans Unicode", "Lucida Grande", Sans-Serif;font-size:12px;width:480px;text-align:left;border-collapse:collapse;margin:20px;}
#box-table-a th{font-size:13px;font-weight:normal;background:#b9c9fe;border-top:4px solid #aabcfe;border-bottom:1px solid #fff;color:#039;padding:8px;}
#box-table-a td{background:#e8edff;border-bottom:1px solid #fff;color:#669;border-top:1px solid transparent;padding:8px;}
#box-table-a tr:hover td{background:#d0dafd;color:#339;}
</style>
<link rel="stylesheet" type="text/css" href="https://ajax.googleapis.com/ajax/libs/jqueryui/1.8/themes/smoothness/jquery-ui.css" />
<script type="text/javascript" src="https://ajax.googleapis.com/ajax/libs/jquery/1.7.2/jquery.min.js"></script>
<script type="text/javascript" src="https://ajax.googleapis.com/ajax/libs/jqueryui/1.8.18/jquery-ui.min.js"></script>
<script type="text/javascript" src="https://www.google.com/jsapi"></script>
<script>
	google.load('visualization', '1.0', {'packages': ['corechart']});
	google.setOnLoadCallback(createTable);
	var currentTime = <%=System.currentTimeMillis()%>;
	var stopSid = '';
	var h24 = 1000*60*60*24;
	var graph_data;
	function createTable() {
	  graph_data = new google.visualization.DataTable();
	  graph_data.addColumn('string', 'Hållplats/Avgång');
	  graph_data.addColumn('number', 'Minsta försening');
	  graph_data.addColumn('number', 'Minsta förväntade försening med 95% Konfidens');
	  graph_data.addColumn('number', 'Maximala förväntad försening med 95% Konfidens');
	  graph_data.addColumn('number', 'Maximala försening');
	  deviationGraph();
	}
	
	function deviationGraph() {
	  var deviationData = [];
	  <% 
	  int minute = 1;
	  Iterator<Entry<Double>> it = stat.getDeviationSamples().getIterator();
	  while (it.hasNext()) {
	      Entry<Double> entry = it.next();
	  %>
	  deviationData.push([new Date(currentTime - 5*<%=minute++%>), <%=entry.value%>]); <%}%>

    var data = new google.visualization.DataTable();
    data.addColumn('datetime', 'Tidpunkt');
    data.addColumn('number', 'Sekunders försening (medel)');
    data.addRows(deviationData);

    new google.visualization.LineChart(document.getElementById('system')).
        draw(data, {vAxes: {title: 'Sekunders försening (medel)'},
                    hAxis: {title: "Tidpunkt"},
                    title: 'Medelförsening med avseende på alla avgångar'});
  }

	$(function() {
	  $('#sendBtn').click( function() {
		  $('#result').hide();
      var from = currentTime-$('#time').val()*h24;
      var data = { 
        from: from,
        to: currentTime
      };
      var sid = $('#stop').val();
      var departure = $('#departure').val();
      if (sid != '' && stopSid != '')
        data.sid = stopSid;
      if (departure != '')
        data.departure = departure;

	    $.get("./Ajax", data , function(data) {
	    	var title = "Hållplats "+$('#stop').val();
	    	if (departure != '') {
	    		title += " avgång "+departure;
	    	}
	    	graph_data.addRow([title, parseFloat(data['LowerConf95%']), parseFloat(data["LowerConf95%"]),
	    	    parseFloat(data["HigherConf95%"]), parseFloat(data['HigherConf95%'])]);
	      $('#resultbody').html('');
	      for(var key in data) {  
	        var tr = '<tr><td>'+key+'</td><td>'+data[key]+'</td></tr>';
	        $('#resultbody').append(tr);
	      }
	      var options = {
	        legend: 'none',
	        animation: {
	            duration: 1000,
	            easing: 'out',
	        },
          series: [{color: 'blue', visibleInLegend: true}, {color: 'red', visibleInLegend: false}],
	        width: 150*graph_data.getNumberOfRows(),
	        height: 500
	      };

	      var chart = new google.visualization.CandlestickChart(
	          document.getElementById('candle_stick'));
	      chart.draw(graph_data, options);
	      $('#result').slideDown('slow');

	    }).error(function(e,m,t) { alert(e+m+t); });
	  });
	});
</script>
<script>
	$(function() {
		$('#result').hide();
		$( "#departure" ).autocomplete({
			source: function( request, response ) {
				$.get("./Ajax?d="+request.term, function(data) {
					var datas = data.split("\n");
					response( $.map( datas, function( item ) {
						var val = item.substr(1);
						val = val.substr(0,val.length-1);
						return {
							label: val,
							value: val
						}
					}));
				});
			},
			minLength: 2
		});
		$( "#stop" ).autocomplete({
			source: function( request, response ) {
				$.get("./Ajax?q="+request.term, function(data) {
					response( $.map( data, function( item ) {
						return {
							label: item.name,
							value: item.name,
							hidden: item.sid
						}
					}));
				}).error(function(e,r,m) {
					 alert(e+r+m);	
				});
			},
			minLength: 2,
			select: function(ui,item) {
				stopSid = item.item.hidden;
			}
		});
	});
</script>
</head>
<body>
<h1>SL Realtime - Medelvärden för förseningar </h1>
  <table>
    <tr>
      <td>
				<table id="box-table-a">
					<tr><th>Hållplats:</th><td><input name="stop" id="stop" /></td></tr>
					<tr><th>Avgång:</th><td><input name="departure" id="departure" /></td></tr>
					<tr>
						<th>Tidsperiod:</th>
						<td>
						<select name="time" id="time">
						  <option value="1">Senast 24 Timmarna</option>
						  <option value="7">Senaste veckan</option>
						  <option value="30">Senaste månaden</option>
						</select>
						</td>
					</tr>
				</table>
				<input type="button" id="sendBtn" value="Beräkna" />
			</td>
      <td>	
	      <div id="candle_stick"></div>
	    </td>
	  </tr>
	</table>
	
	<div id="result">
		<table id="box-table-a">
			<tr><th></th><th>Värde</th></tr>
			<tbody id="resultbody">
			</tbody>
		</table>
	</div>
	
	<div id="system">
	</div>
	
</body>
</html>