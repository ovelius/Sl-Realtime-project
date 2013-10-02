<%@ page import="se.locutus.util.Constants"  language="java" contentType="text/html; charset=ISO-8859-1"
    pageEncoding="ISO-8859-1"%>
<%

if (request.getSession().getAttribute(Constants.SESSION_ATTR) != null) {
  response.sendRedirect("./");
}
if ("goalkeeper".equals(request.getParameter("pass"))) {
  request.getSession().setAttribute(Constants.SESSION_ATTR, "true");
  response.sendRedirect("start.jsp");
}
%>
<!DOCTYPE html PUBLIC "-//W3C//DTD HTML 4.01 Transitional//EN" "http://www.w3.org/TR/html4/loose.dtd">
<html>
<body>
<h2>Poo choo login!</h2>
<form method="post">
  <input type="password" name="pass" />
  <input type="submit" />
</form>
</body>
</html>