<%@ page isErrorPage="true" import="java.io.*, se.locutus.util.Stat" contentType="application/json"%>

<% 
Stat.execption(exception);
StackTraceElement[] trace =  exception.getStackTrace();
exception.printStackTrace(System.err);
int i = 4;
%>

{'min':'','dataAge':'50','line1':'FEL:<%=exception.toString()%>',
'line2':'<% for(StackTraceElement el : trace) if(el.getFileName() != null) { if( i == 0) break; i--;  %><%=el.getFileName()%>(<%=el.getLineNumber()%>) <%} %>'}
