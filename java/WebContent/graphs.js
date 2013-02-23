  function responseChart(chart_data, id, title) {
    var data = new google.visualization.DataTable();
    for (var i in chart_data) {
      if (chart_data[i][3] == 'null') {
        chart_data[i][3] = null;
      }
    }
    data.addColumn('number', 'time');
    data.addColumn('number', 'Requests');
    data.addColumn('number', 'Average response time');
    data.addColumn({type: 'string', role: 'annotation'}); 
    data.addRows(chart_data);

    new google.visualization.AreaChart(document.getElementById(id)).
       draw(data, {vAxes: {0: {logScale: false, title: 'Request count', viewWindowMode:'explicit', viewWindow:{min:0}},
                           1: {logScale: false, title: 'Avg(ms)',  viewWindowMode:'explicit', viewWindow:{min:0}}},
                   hAxis: {title: "Time ago"},
                   title: title,
                   displayAnnotations: true,
                   series: { 0: {targetAxisIndex: 0},
                             1: {targetAxisIndex: 1},
                             2: {targetAxisIndex: 1}}});
  }