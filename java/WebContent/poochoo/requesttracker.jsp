<%@ page language="java"  import="java.io.File, se.locutus.util.Constants, se.poochoo.proto.Messages,se.poochoo.*,se.locutus.servlets.Fetcher,se.locutus.connection.*, java.util.*" contentType="text/html; charset=ISO-8859-1"
    pageEncoding="UTF-8"%>
<%
if (request.getSession().getAttribute(Constants.SESSION_ATTR) == null) {
  response.sendRedirect("./login.jsp");
  return;
}
if (request.getParameter("deleteFile") != null) {
  String fileName = "./" + UserFeedbackHandler.FEEDBACK_DIR + "/" + request.getParameter("deleteFile");
  if (fileName.lastIndexOf(".") == 0) {
    new File(fileName).delete();
  }
}
List<String> debugFiles = UserFeedbackHandler.listAllFeedbackFiles();
BucketSaver<Messages.SmartRequest, Messages.SmartResponse> requestReponseSave =
    SmartRequestHandler.getRequestReponseSave(); 
BucketSaver<Messages.SmartRequest, Exception> requestExceptionSaver =
    SmartRequestHandler.getRequestExceptionSaver();
%>
<!DOCTYPE html PUBLIC "-//W3C//DTD HTML 4.01 Transitional//EN" "http://www.w3.org/TR/html4/loose.dtd">
<html>
<head>
<meta http-equiv="Content-Type" content="text/html; charset=ISO-8859-1">
<title>SL Realtime Request tracker</title>
<style>
#box-table-a th{font-size: 13px;font-weight: normal;background: #B9C9FE;border-top: 4px solid #AABCFE;border-bottom: 1px solid white;color: #039;padding: 8px;}
#box-table-a{float:left;font-family:"Lucida Sans Unicode", "Lucida Grande", Sans-Serif;font-size:12px;width:480px;text-align:left;border-collapse:collapse;margin:20px;}
#box-table-a th{font-size:13px;font-weight:normal;background:#b9c9fe;border-top:4px solid #aabcfe;border-bottom:1px solid #fff;color:#039;padding:8px;}
#box-table-a td{background:#e8edff;border-bottom:1px solid #fff;color:#669;border-top:1px solid transparent;padding:8px;}
#box-table-a tr:hover td{background:#d0dafd;color:#339;}
</style>
<script type="text/javascript" src="https://ajax.googleapis.com/ajax/libs/jquery/1.7.2/jquery.min.js"></script>
<script>
function toggle(id) {
  var display = document.getElementById(id).style.display;
  if (display == "inline") {
    document.getElementById(id).style.display = "none";
  } else {
    document.getElementById(id).style.display = "inline";
  }
}
</script>
</head>
<body>
<h1>Requests</h1>
  <table id="box-table-a">
  <tr><th>Request</th><th>Response</th><th>Debug link</th></tr>
  <%
  for (int i = 0; i < requestReponseSave.getSize(); i++) {
    Messages.SmartRequest cRequest = requestReponseSave.getFirst(i);
    Messages.SmartResponse cResponse = requestReponseSave.getSecond(i);
    int responseSize = cResponse.toByteArray().length;
    int requestSize = cRequest.toByteArray().length;
  %>
    <tr>
      <td>
        <a href="#" onclick="toggle('q<%=i%>')">request <%=requestSize%> bytes</a><br/>
        <pre id="q<%=i%>" style="display:none"><%=cRequest%></pre>
      </td>
      <td>
        <a href="#" onclick="toggle('p<%=i%>')">response <%=responseSize%> bytes</a><br/>
        <pre id="p<%=i%>" style="display:none">
          <% if (responseSize < 2000)  {%>
          <%=cResponse%>
          <% } else { %>
          Too big to show!
          <% } %>
        </pre>
      </td>
      <td>
        <a href="./requestdebug.jsp?i=<%=i%>">Debug query</a><br/>
      </td>
    </tr>
   <%
   }
   %>
   </table>
<h1>Exceptions</h1>
  <table id="box-table-a">
  <tr><th>Request</th><th>Exception</th></tr>
  <%
  for (int i = 0; i < requestExceptionSaver.getSize(); i++) {
    Exception e = requestExceptionSaver.getSecond(i);
  %>
    <tr>
      <td><%=requestExceptionSaver.getFirst(i)%></td>
      <td>
         <a href="#" onclick="toggle('e<%=i%>')"><%=e%></a>
         <pre id="e<%=i%>" style="display:none">
           <% for (StackTraceElement el : e.getStackTrace()) { %>
             <%=el%>
           <% } %>
         </pre>
      </td>
    </tr>
   <%
   }
   %>
   </table>
<h1>User feedback reports</h1>
  <table id="box-table-a">
  <tr><th>Name</th><th>Debug</th></tr>
  <%
  for (String file : debugFiles) {
  %>
  <tr>
    <td><%=file%></td>
    <td><a href="./requestdebug.jsp?file=./<%=UserFeedbackHandler.FEEDBACK_DIR + "/" + file%>">Debug query</a><br/></td>
    <td><a href="?deleteFile=<%=file%>">Delete</a><br/></td>
  </tr>
  <%
  }
  %>
  </table>
</body>
</html>