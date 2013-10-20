package se.locutus.connection;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.StringReader;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import javax.servlet.http.HttpServletRequest;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;

import org.w3c.dom.Document;
import org.xml.sax.InputSource;
import org.xml.sax.SAXException;

import com.google.common.collect.Lists;

import se.locutus.util.Clock;
import se.locutus.util.Constants;
import se.locutus.util.Debug;
import se.locutus.util.Entry;
import se.locutus.util.ExceptionTracker;
import se.locutus.util.TimedDataSample;

public class DocumentManager implements RPCStat {

  private DocumentBuilderFactory factory;
  private ConnectionManager connections;
  private int totalerrors = 0;
  private int errorsample = 0;
  private int documentsample = 0;
  private int createdConnections = 0;

  private TimedDataSample fetchStatistis = new TimedDataSample(60, 60*1000);

  public DocumentManager() throws ParserConfigurationException {
    factory = DocumentBuilderFactory.newInstance();
      factory.setIgnoringElementContentWhitespace(true);
      connections = new ConnectionManager();
      Debug.addStat(this);
  }

  private static DocumentManager instance;
  public static boolean useSecondaryMethod = false;

  public static TimedDataSample getConnectionStats() throws ParserConfigurationException {
    if (instance == null) {
      instance = new DocumentManager();
    }
    return instance.fetchStatistis;
  }

  private boolean ShouldSwitch() {
    if(documentsample > 100 && errorsample > 20) {
      return true;
    } else  if(documentsample++ > 100) {
      documentsample = 0;
      errorsample = 0;
    }
    return false;
  }

  private static List<Document> mockedDocuments = Lists.newArrayList();
  public static void mockNextDocumentWith(Document d) {
    mockedDocuments = Lists.newArrayList(d);
  }
  public static void mockNextDocumentWith(String data) {
    try {
      if (instance == null) {
        instance = new DocumentManager();
      }
      mockNextDocumentWith(instance.factory.newDocumentBuilder()
          .parse(new InputSource(new StringReader(data))));
    } catch (ParserConfigurationException e) {
      ExceptionTracker.reportException(e);
      e.printStackTrace();
    } catch (SAXException e) {
      ExceptionTracker.reportException(e);
      e.printStackTrace();
    } catch (IOException e) {
      ExceptionTracker.reportException(e);
      e.printStackTrace();
    }
  }
  public static void mockNextDocumentWith(File file) {
    try {
      if (instance == null) {
        instance = new DocumentManager();
      }
      mockNextDocumentWith(instance.factory.newDocumentBuilder()
          .parse(new FileInputStream(file)));
    } catch (ParserConfigurationException e) {
      ExceptionTracker.reportException(e);
      e.printStackTrace();
    } catch (SAXException e) {
      ExceptionTracker.reportException(e);
      e.printStackTrace();
    } catch (IOException e) {
      ExceptionTracker.reportException(e);
      e.printStackTrace();
    }
  }

  private String getDataForUri(String uri) {
    Entry<Double> sample = fetchStatistis.getFirstSample(); 
    long responseSample = sample == null ? 800 : 
                          (long)Math.min((long)(double)sample.value, 4000);
    HTTPSConnection c = connections.getConnection(responseSample);
    String data = c.Request(uri);
    if (data.length() < 400) {
      c.zeroResponse();
    } else {
      c.nonZeroResponse();
    }
    return data;
  }

  private Document getDocumentForUri(String uri){
    if(ShouldSwitch()) {
      useSecondaryMethod = true;
    }
    try {
      long time = Clock.currentTimeMillis();
      Document d = null;
  
      if(useSecondaryMethod) {
        d = factory.newDocumentBuilder().parse(Constants.DOMAIN_PREFIX+uri);
        fetchStatistis.Collect(Clock.currentTimeMillis()-time);
        return d;
      } else {
        String logUri = uri;
        if(logUri.contains("key="))
          logUri = logUri.replaceAll("key=\\w+", "key=xxx");
        Debug.print(DocumentManager.class, "Fetching document with uri "+logUri);
        String data = getDataForUri(uri);
        // Ugly hack to close connections to bad server.
        d = factory.newDocumentBuilder().parse(new InputSource(new StringReader(data)));
        if (fetchStatistis.Collect(Clock.currentTimeMillis()-time)) {
          int connectionDelta = connections.createdConnections() - createdConnections;
          if (connectionDelta > 0) {
            fetchStatistis.addEvent("created "+connectionDelta+" connections");
          }
          createdConnections = connections.createdConnections();
        }
        return d;
      }
    } catch (SAXException e) {
      ExceptionTracker.reportException(e);
      Debug.print(DocumentManager.class, "Could not parse document:"+e.toString());
      e.printStackTrace();
    } catch (IOException e) {
      ExceptionTracker.reportException(e);
      Debug.print(DocumentManager.class, "Could not load document:"+e.toString());
      e.printStackTrace();
    } catch (ParserConfigurationException e) {
      ExceptionTracker.reportException(e);
      Debug.print(DocumentManager.class, "Bad parser configuration:"+e.toString());
      e.printStackTrace();
    }
    totalerrors++; 
    errorsample++;
    return null;
  }

  @Override
  public void getStatistics(Map<String, String> map,
      HttpServletRequest request, boolean write) {

    if(write) {
      useSecondaryMethod ="true".equals(request.getParameter("UseSecondaryMethod"));
    }

    map.put("_cmdUseSecondaryMethod", ""+useSecondaryMethod);
    map.put("DocumentErrors", ""+totalerrors);
  }

 
  public static Document getDocument(String uri) {
    if (!mockedDocuments.isEmpty()) {
      return mockedDocuments.remove(0);
    }
    if (instance == null) {
      try {
        instance = new DocumentManager();
      } catch (ParserConfigurationException e) {
        ExceptionTracker.reportException(e);
        // TODO Auto-generated catch block
        e.printStackTrace();
      }
    }
    return instance.getDocumentForUri(uri);
  }


  public static void fetchInNewThread(final String uri, final long delay) {
    new Thread() {
      @Override
      public void run() {
        try {
          sleep(delay);
        } catch (InterruptedException e) {
          ExceptionTracker.reportException(e);
          e.printStackTrace();
        }
        long time = Clock.currentTimeMillis();
        Document doc = getDocument(uri);
        System.out.println("Document:"+doc.toString());
        System.out.println("Time(ms): "+(Clock.currentTimeMillis()-time));
      }
    }.start();
  }
  /**
   * @param args
   */
  public static void main(String[] args) {
    fetchInNewThread("/sl/realtid/GetDpsDepartures.XML?key=8fbd90b5dbc153fbbe04a4aa1389f4e2&timeWindow=60&siteId=1002",0);
    fetchInNewThread("/sl/realtid/GetDpsDepartures.XML?key=8fbd90b5dbc153fbbe04a4aa1389f4e2&timeWindow=60&siteId=9002",100);
    fetchInNewThread("/sl/realtid/GetDpsDepartures.XML?key=8fbd90b5dbc153fbbe04a4aa1389f4e2&timeWindow=60&siteId=9001",800);
    fetchInNewThread("/sl/realtid/GetDpsDepartures.XML?key=8fbd90b5dbc153fbbe04a4aa1389f4e2&timeWindow=60&siteId=9200",3000);
    fetchInNewThread("/sl/realtid/GetDpsDepartures.XML?key=8fbd90b5dbc153fbbe04a4aa1389f4e2&timeWindow=60&siteId=1003",400);
    fetchInNewThread("/sl/realtid/GetDpsDepartures.XML?key=8fbd90b5dbc153fbbe04a4aa1389f4e2&timeWindow=60&siteId=1002",40);
    fetchInNewThread("/sl/realtid/GetDpsDepartures.XML?key=8fbd90b5dbc153fbbe04a4aa1389f4e2&timeWindow=60&siteId=9002",100);
    fetchInNewThread("/sl/realtid/GetDpsDepartures.XML?key=8fbd90b5dbc153fbbe04a4aa1389f4e2&timeWindow=60&siteId=9001",800);
    fetchInNewThread("/sl/realtid/GetDpsDepartures.XML?key=8fbd90b5dbc153fbbe04a4aa1389f4e2&timeWindow=60&siteId=9200",3000);
    fetchInNewThread("/sl/realtid/GetDpsDepartures.XML?key=8fbd90b5dbc153fbbe04a4aa1389f4e2&timeWindow=60&siteId=1003",400);
    fetchInNewThread("/sl/realtid/GetDpsDepartures.XML?key=8fbd90b5dbc153fbbe04a4aa1389f4e2&timeWindow=60&siteId=9200",12000);
    fetchInNewThread("/sl/realtid/GetDpsDepartures.XML?key=8fbd90b5dbc153fbbe04a4aa1389f4e2&timeWindow=60&siteId=9200",60000);
    fetchInNewThread("/sl/realtid/GetDpsDepartures.XML?key=8fbd90b5dbc153fbbe04a4aa1389f4e2&timeWindow=60&siteId=9200",80000);
    fetchInNewThread("/sl/realtid/GetDpsDepartures.XML?key=8fbd90b5dbc153fbbe04a4aa1389f4e2&timeWindow=60&siteId=9200",80100); 
  }



}
