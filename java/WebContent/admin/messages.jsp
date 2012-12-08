<%@ page language="java" contentType="text/html; charset=UTF-8"
    pageEncoding="UTF-8"%>
<%@ page import="java.util.ArrayList,se.locutus.db.Message" %>    
<% 

if( session.getAttribute("user") == null) {
	response.sendRedirect("./login.jsp");
	return;
}

if( request.getParameter("create") != null) {
	int api = Integer.parseInt(request.getParameter("api"));
	String msg = request.getParameter("longMessage");
	String url = request.getParameter("url");
	boolean forceUpdate = request.getParameter("forceUpdate") != null;
	Message.storeMessage(api, url, msg, msg, forceUpdate);
	response.sendRedirect("./messages.jsp");
	return;
}
	
		



ArrayList<Message> messages = Message.getAll();

%>


<!DOCTYPE html PUBLIC "-//W3C//DTD HTML 4.01 Transitional//EN" "http://www.w3.org/TR/html4/loose.dtd">
<html>
<head>
<meta http-equiv="Content-Type" content="text/html; UTF-8">
<title>Messages</title>
</head>
<body>
<table>
<%
for( Message m : messages) {
%>
<%=m.toHTMLTable() %>
<% } %>
</table>

<form method="POST"
>
api:<input name="api" /> <br />
longmsg:<input name="longMessage" /><br />
url:<input name="url" /><br />
forced: <input type="checkbox" name="forceUpdate" /><br />
<input type="submit" name="create" value="y" />
</form>

</body>
</html>