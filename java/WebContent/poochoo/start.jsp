<%@ page import="se.locutus.util.Constants" language="java" contentType="text/html; charset=ISO-8859-1"
    pageEncoding="ISO-8859-1"%>
<% 
if (request.getSession().getAttribute(Constants.SESSION_ATTR) == null) {
  response.sendRedirect("./login.jsp");
  return;
}
%>
<!DOCTYPE html PUBLIC "-//W3C//DTD HTML 4.01 Transitional//EN" "http://www.w3.org/TR/html4/loose.dtd">
<html>
<body>
<iframe width="420" height="315" src="//www.youtube.com/embed/OelTJ5iJpvo" frameborder="0">
</iframe><!--  ?autoplay=1-->
</body>
</html>