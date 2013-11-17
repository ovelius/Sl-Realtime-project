package se.locutus.connection;

import java.io.BufferedInputStream;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.net.UnknownHostException;
import java.util.Map;

import javax.net.ssl.SSLSocket;
import javax.net.ssl.SSLSocketFactory;
import javax.servlet.http.HttpServletRequest;

import se.locutus.util.Clock;
import se.locutus.util.Debug;
import se.locutus.util.ExceptionTracker;
import se.poochoo.Statistics;
import se.poochoo.VariableValues;
import se.poochoo.VariableValues.Variable;

public class HTTPSConnection extends Thread {

  public static class RequestFailureException extends Exception {
    private static final long serialVersionUID = 1L;

    public RequestFailureException(IOException e) {
      super(e);
    }

    public RequestFailureException(String string) {
      super(string);
    }
  }

  private SSLSocket socket;
  private BufferedWriter out;
  private BufferedInputStream in;
  private String host;
  private boolean closed = true;
  private String requestData = null;
  private long lastUsed;
  private long lastResponseTime = 800;

  private int zeroResponse = 0;

  int bufferpos = 0;
  int inbuffer = 0;
  byte[] buff = new byte[100*1024];

  private static int successful = 0;
  private static int failed = 0;
  private static int created = 0;

  private String readLine() throws IOException {
    int startposition = bufferpos - inbuffer;
    boolean closed = false;
    for(closed = in.read(buff, bufferpos++, 1) == -1;
        !closed && buff[bufferpos-1] != 13;
        closed = in.read(buff, bufferpos++, 1) == -1);
    if(in.read(buff, bufferpos, 1) != -1 && buff[bufferpos] != 10) {
      ++inbuffer;
    }
    if(closed) return null;
    String line = new String(buff, startposition, bufferpos-startposition-1);
    //Debug.print(getClass(), "Readline:"+line);
    return line;
  } 

  public boolean isValid() {
     return !closed;
   }

  public long LastUsedMs() {
   return (Clock.currentTimeMillis() - lastUsed);
  }

  public boolean isBusy() {
    return LastUsedMs() < (lastResponseTime * 2);
  }

  public void zeroResponse() {
    zeroResponse++;
    if (zeroResponse > 3) {
      Debug.print(getClass(), "Dropping connections, too many zero responses");
      close();
    }
  }
  public void nonZeroResponse() {
    this.zeroResponse = 0;
  }
   public HTTPSConnection(String host, int port, long expectedResponseTime) {
     SSLSocketFactory f = (SSLSocketFactory) SSLSocketFactory.getDefault();
     created++;
     lastResponseTime = expectedResponseTime;
     try {
       socket = (SSLSocket) f.createSocket(host, port);
       out = new BufferedWriter(new OutputStreamWriter( socket.getOutputStream()));
       in = new BufferedInputStream( socket.getInputStream() );
       this.host = host;
       closed = false;
     } catch (UnknownHostException e) {
       ExceptionTracker.reportException(e);
       failed++;
       e.printStackTrace();
     } catch (IOException e) {
       ExceptionTracker.reportException(e);
       failed++;
       e.printStackTrace();
     }
   }

  private int readContentLength() throws IOException {
    final String contentLength = "Content-Length: ";
    String line = null;
    try {
      while( !closed && (line=readLine())!= null && !"".equals(line)) {
        if( line.startsWith(contentLength)) {
          int length = Integer.parseInt(line.substring(contentLength.length()));
          return length;
        }
      }
    } catch (NumberFormatException e) {
      e.printStackTrace();
    }
    Debug.print(HTTPSConnection.class, "No content length?");
    return 0;
  }

  private void notifyError(String reason) {
    if (this.requestData != null) {
      Statistics.report("unexpectedResponseData");
      this.requestData = null;
    }
    Statistics.report(reason);
    synchronized(this) {
      this.notify();
    }
  }

  private void notifyResponseLoaded(String data) {
    if ("".equals(data)) {
      Statistics.report("emptyResponseData");
    } else if (data == null) {
      Statistics.report("nullResponseData");
    }
    this.requestData = data;
    synchronized(this) {
      this.notify();
    }
  }

  @Override
  public void run() {
    String line = null;
    try {
      while( !closed && (line=readLine())!= null) {
        if( "".equals(line)) {
          Debug.print(HTTPSConnection.class,"Connection closed due to empty line");
          close();
        } if( line.equals("HTTP/1.1 200 OK")) {
          int contentLength = readContentLength();
          if (contentLength == 0) { 
            notifyError("zeroContentLength");
            return;
          }
          Debug.print(HTTPSConnection.class, "Read contentLength:"+contentLength);
          String line2;
          while (true) {
            line2 = readLine();
            if(line2.equals("")) {
              break;
            }
          }
          int totalRead = 0;
          while(totalRead < contentLength) {
            int left = contentLength-totalRead;
            totalRead +=in.read(buff, bufferpos+totalRead, left);
          }

          String data = new String(buff,bufferpos,contentLength, "UTF8");
          successful++;
          bufferpos = 0;
          notifyResponseLoaded(data);
        } else if(line.startsWith("HTTP/1.1")) {
          Debug.print(HTTPSConnection.class,"HTTP response code error: "+line);
          notifyError("HTTPErrorResponseCode");
          failed++;
          break;
        } else {
          Debug.print(HTTPSConnection.class,"Malformed HTTP response line: "+line);
          notifyError("HTTPErrorMalformedResponse");
          failed++;
          break;
        }
      }
    } catch (Exception e) {
      notifyError("HTTPErrorException" + e.getMessage());
      ExceptionTracker.reportException(e);
      failed++;
      e.printStackTrace();
    }
    Debug.print(this.getClass(), "Closed due to timeout after " +LastUsedMs());
    close();
  }

  private String buildHTTPGet(String URI) {
    StringBuilder sb = new StringBuilder();
    sb.append("GET ");
    sb.append(URI);
    sb.append(" HTTP/1.1\r\n");
    sb.append("Host: ");
    sb.append(host);
    sb.append("\r\n");
    sb.append("Connection: Keep-Alive\r\n");
    sb.append("Cache-Control: max-age=0\r\n");
    sb.append("\r\n"); // end of HTTP request */
    return sb.toString();
  }

  public synchronized String request(String URI) throws RequestFailureException {
    requestData = null;
    lastUsed = Clock.currentTimeMillis();
    try {
      out.write(buildHTTPGet(URI));
      out.flush();
    } catch(IOException e) {
      ExceptionTracker.reportException(e);
      close();
      Statistics.report("ConnectionWriteException");
      throw new RequestFailureException(e);
    }
    String data = null;
    synchronized (this) {
      try {
        Debug.printFormat(this.getClass(), "Waiting for response...");
        wait(VariableValues.getCurrentScoreFor(Variable.WAIT_TIME_HTTP_RESPONSE));
        data = requestData;
      } catch (InterruptedException e) {
        ExceptionTracker.reportException(e);
        close();
        e.printStackTrace();
      }
    }
    lastResponseTime = Clock.currentTimeMillis()-lastUsed;
    if (lastResponseTime > VariableValues.getCurrentScoreFor(Variable.WAIT_TIME_HTTP_RESPONSE)) {
      Statistics.report("UnacceptableConnectionResponseTime");
      if (data == null) {
        Statistics.report("UnacceptableConnectionResponseTimeAndNoData");
      } else {
        Statistics.report("UnacceptableConnectionResponseTimeHasData");
      }
      close();
    }
    if (data == null) {
      Statistics.report("ConnectionReturningNoData");
      throw new RequestFailureException("Response is null");
    }
    return data;
  }

   public void close() {
     try {
      out.close();
      in.close();
      socket.close();
      closed = true;
    } catch (IOException e) {
      // TODO Auto-generated catch block
      e.printStackTrace();
    }
   }

  @Override
  public String toString() {
     return "https://"+this.host+" (Last used ms ago:"+(Clock.currentTimeMillis()-this.lastUsed)+", response time:"+lastResponseTime+")";
  }
   

  public static void getStatistics(Map<String, String> map,
        HttpServletRequest request) {     

     map.put("SuccessfulRequestHTTP200", ""+successful);
     map.put("FailedRequests", ""+failed);
     map.put("CreatedHTTPSConnectionObjects", ""+created);
   }
}
