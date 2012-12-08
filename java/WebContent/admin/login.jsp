<%@ page language="java" contentType="text/html; charset=UTF-8"
    pageEncoding="UTF-8"%>
<%@ page import="java.util.ArrayList,se.locutus.db.Message" %>    
<% 

String pass = request.getParameter("pass");
if( "keytronic".equals(pass)) {
	session.setAttribute("user","yes"); 
	response.sendRedirect("./messages.jsp");
}
%>


<!DOCTYPE html PUBLIC "-//W3C//DTD HTML 4.01 Transitional//EN" "http://www.w3.org/TR/html4/loose.dtd">
<html>
<head>
<meta http-equiv="Content-Type" content="text/html; UTF-8">
<title>Login</title>
</head>
<body>

<form method="POST">
Pass:<input name="pass" />
</form>

</body>
</html>