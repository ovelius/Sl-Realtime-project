<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib uri="http://java.sun.com/jsp/jstl/core" prefix="c" %>
<html>
    <head>
        <title>Hello Page</title>
    </head>
    <body>
        <h2>Find stop</h2>
         <form method="get" action="./stops">
           <input type="text" name="stopSearch" >
           <input type="submit" value="Find stop!"/>
         </form>
    </body>


<h2>Search results:</h2>


<ul>
<c:forEach var="stop" items="${stopSearchResponse.getStopDataList()}">
  <li><a href="./stops?stopId=${stop.getSite().getStrSiteId()}">${stop.getCanonicalName()} - ${stop.getSite().getStrSiteId()}</a></li>
</c:forEach>
</ul>

</html>