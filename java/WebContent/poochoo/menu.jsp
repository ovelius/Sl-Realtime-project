<%@page import="se.poochoo.VariableValues.Variable"%>
<%@  page language="java" import="se.poochoo.*,  se.locutus.servlets.*, se.poochoo.fetchchain.*" contentType="text/html; charset=ISO-8859-1"
    pageEncoding="ISO-8859-1"%>
<%
ApiFailureFunction apiFailureFunction =
    Fetcher.injector.getInstance(ApiFailureFunction.class);
%>
<!DOCTYPE html PUBLIC "-//W3C//DTD HTML 4.01 Transitional//EN" "http://www.w3.org/TR/html4/loose.dtd">
<html>
<head>
<script type="text/javascript" src="https://ajax.googleapis.com/ajax/libs/jquery/1.7.2/jquery.min.js"></script>
<script type="text/javascript">
var src =new Array(
    "http://static.tvfanatic.com/images/gallery/eric-cartman-picture.jpg",
    "http://images2.fanpop.com/image/answers/66000/66030_1261066253426_222_300.jpg",
    "http://upload.wikimedia.org/wikipedia/en/2/2b/Watson_south_park_character.JPG",
    "http://images3.wikia.nocookie.net/__cb20111231211060/southpark/images/7/77/DamienThorn.png",
    "http://images3.wikia.nocookie.net/__cb20111117120918/southpark/images/0/06/ButtersStotch.png",
    "http://images.sodahead.com/polls/002448759/559724019_South_Park___Stan_Marsh_by_Sonic_Gal007_answer_6_xlarge.png",
    "http://upload.wikimedia.org/wikipedia/en/1/1e/SouthParkChef.png",
    "http://images1.wikia.nocookie.net/__cb20100414195642/southpark/images/f/fe/MrsBroflovski.png",
    "http://images1.wikia.nocookie.net/__cb20120109031603/southpark/images/6/69/Kyleschwartztransparent.png",
    "http://sportsprovocateur.files.wordpress.com/2012/03/south-park-timmy.jpg",
    "http://images2.fanpop.com/image/photos/9500000/South-Park-Characters-south-park-9501050-250-316.jpg",
    "http://images3.wikia.nocookie.net/__cb20111229175659/southpark/images/9/93/Wendy-happy.png",
    "http://laughingsquid.com/wp-content/uploads/mr-hankey.jpg",
    "http://images1.wikia.nocookie.net/__cb20120314220615/southpark/images/3/33/OfficerBarbrady.png",
    "http://userserve-ak.last.fm/serve/_/38810379/Eric+Cartman+Moy+Williams+121760_1231699944697_319_300.jpg",
    "http://icons.iconarchive.com/icons/sykonist/south-park/256/Butters-Professor-Chaos-icon.png");
var index = Math.floor(Math.random() * src.length);
$(document).ready(function(){
  document.getElementById('footer').src = src[index];	
});

</script>
</head>
<body>
<h1><a href="./start.jsp" target="content">Poo choo</a></h1>
<h2>Sl API health sample</h2>
<ul>
  <li>Failure ratio: <%=apiFailureFunction.getCurrentFailureRate()%></li>
  <li>Sample size: <%=apiFailureFunction.getSampleSize()%></li>
</ul>
<h2>Health overview</h2>
<ul>
  <li><a href="./requesttracker.jsp" target="content">Recent requests</a></li>
  <li><a href="./scorekeeper.jsp" target="content">Variable values</a></li>
  <li><a href="./dashboard.jsp" target="content">Statistics</a></li>
  <li><a href="./graphboard.jsp" target="content">Graphs</a></li>
  <li><a href="./logs.jsp" target="content">Logs</a></li>
</ul>
<h2>Debug tools</h2>
<ul>
  <li><a href="./requestsender.jsp" target="content">Send custom request</a></li>
  <li><a href="./stopdebug.jsp" target="content">Debug a stop</a></li>
  <li><a href="./settings.jsp" target="content">Advanced DB settings</a></li>
  <li><a href="./sql.jsp" target="content">SQL update/query</a></li>
</ul>
  <img id="footer" width="200" style="position:aboslute; bottom 5px;">
</body>
</html>