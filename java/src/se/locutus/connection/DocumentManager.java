package se.locutus.connection;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.StringReader;
import java.util.List;
import java.util.Map;

import javax.servlet.http.HttpServletRequest;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;

import org.w3c.dom.Document;
import org.xml.sax.InputSource;
import org.xml.sax.SAXException;

import se.locutus.connection.HTTPSConnection.RequestFailureException;
import se.locutus.util.Clock;
import se.locutus.util.Constants;
import se.locutus.util.Debug;
import se.locutus.util.Entry;
import se.locutus.util.ExceptionTracker;
import se.locutus.util.TimedDataSample;
import se.poochoo.Statistics;

import com.google.common.collect.Lists;

public class DocumentManager implements RPCStat {

  private static DocumentManager instance;
  public static DocumentManager getInstance() {
    if (instance == null) {
      try {
        instance = new DocumentManager();
      } catch (ParserConfigurationException e) {
        throw new RuntimeException(e);
      }
    }
    return instance;
  }

  private DocumentBuilderFactory factory;
  private ConnectionManager connections;
  private int totalerrors = 0;
  private int errorsample = 0;
  private int documentsample = 0;
  public static boolean useSecondaryMethod = false;

  private TimedDataSample fetchStatistis = new TimedDataSample(60, 60*1000);

  private DocumentManager() throws ParserConfigurationException {
    factory = DocumentBuilderFactory.newInstance();
    factory.setIgnoringElementContentWhitespace(true);
    connections = new ConnectionManager();
    Debug.addStat(this);
  }


  public String getDataForUri(String uri) {
    return getDataForUriWithRetries(uri, 2);
  }

  public String getDataForUriWithRetries(String uri, int retries) {
    String data = null;
    while (--retries > 0 && data == null) {
      data = getDataForUriInternal(uri);
      if (data == null && retries > 0) {
        Statistics.report("getDataForUriRetry");
      }
    }
    return data;
  }

  private String getDataForUriInternal(String uri) {
    String data = null;
    HTTPSConnection c = null;
    if (mockedData.isEmpty()) {
      Entry<Double> sample = fetchStatistis.getFirstSample(); 
      long responseSample = sample == null ? 800 : 
           (long)Math.min((long)(double)sample.value, 4000);
      c = connections.getConnection(responseSample);
      try {
        data = c.request(uri);
      } catch (RequestFailureException e) {
        Statistics.report("requestFailureExcpetion");
        return null;
      }
    } else {
      data = mockedData.remove(0);
    }
    if (c != null) {
      // Ugly hack to close connections to bad server.
      if (data.length() < 400) {
        c.zeroResponse();
      } else {
        c.nonZeroResponse();
      }
    }
    return data;
  }

  public Document getDocumentForUri(String uri){
    if (!mockedDocuments.isEmpty()) {
      return mockedDocuments.remove(0);
    }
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
        Debug.printFormat(DocumentManager.class, "Fetching document with uri %s", logUri);
        String data = getDataForUri(uri);
        d = factory.newDocumentBuilder().parse(new InputSource(new StringReader(data)));
        if (fetchStatistis.Collect(Clock.currentTimeMillis()-time)) {
          // Fixme int connectionDelta = connections.createdConnections() - createdConnections;
          // if (connectionDelta > 0) {
//            fetchStatistis.addEvent("created "+connectionDelta+" connections");
  //      }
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

  public TimedDataSample getConnectionStats(){
    return fetchStatistis;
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
  private static List<String> mockedData = Lists.newArrayList();
  public static void mockDataFetchWith(String data) {
    mockedData.add(data);
  }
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
}
