<%@ page isErrorPage="true" import="java.io.*, se.locutus.servlets.*, se.poochoo.fetchchain.*, java.util.Map, se.locutus.util.*" contentType="application/json"%>

<% 
ApiFailureFunction apiFailureFunction =
  Fetcher.injector.getInstance(ApiFailureFunction.class);
String errorString = apiFailureFunction.getErrorMessage();
ExceptionTracker.reportException(exception);
StackTraceElement[] trace =  exception.getStackTrace();
Map<String, String[]> parameters = request.getParameterMap();
System.err.println("Ooga booga error at /" + request.getRequestURI());
System.err.println("  Parameters:");
for (String key : parameters.keySet()) {
  String[] value = parameters.get(key);
  if (value != null && value.length > 0)
    System.err.println("  " + key + "=" + value[0]);
  else
    System.err.println("  " + key + "=<not set>");
}
exception.printStackTrace(System.err);
int i = 4;
%>
<% if (!apiFailureFunction.hasOutage()) { %>
{'min':'','dataAge':'50','line1':'FEL:<%=exception.toString()%>',
'line2':'<% for(StackTraceElement el : trace) if(el.getFileName() != null) { if( i == 0) break; i--;  %><%=el.getFileName()%>(<%=el.getLineNumber()%>) <%} %>'}
<% } else { %>
{'min':'','dataAge':'50','line1':'SL API ERROR',
'line2':'<%=errorString%>'}
<% } %>