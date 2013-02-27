package se.locutus.sl.realtidhem.test.util;

import java.util.Map;

import se.locutus.sl.realtidhem.util.ContentLoader;

public class ContentLoaderTester extends ContentLoader {

  private static String data = null;
  private static long responseTime = 0;
  private static String nextUrl = null;

  public static void mockNextResponse(String response) {
    data = response;
  }
  public static void assertNextUrl(String url) {
    nextUrl = url;
  }
  public static void setResponseTime(long time) {
    responseTime = time;
  }

  private void sleep() {
    try {
      Thread.sleep(responseTime);
    } catch (InterruptedException e) {
      // TODO Auto-generated catch block
      e.printStackTrace();
    }
  }

  @Override
  public String postToUrl(String url, Map<String, String> parameters) {
    if (nextUrl != null && !nextUrl.equals(url)) {
      throw new RuntimeException(
          "Next url was "+url+" expected "+nextUrl);
    }
    if (data == null) {
      throw new RuntimeException("Must mock data mockNextResponse(data) before requesting it");
    }
    sleep();
    String t = data;
    data = null;
    return t;
  }

  @Override
  public String loadUrl(String url) {
    if (nextUrl != null && !nextUrl.equals(url)) {
      throw new RuntimeException(
          "Next url was "+url+" expected "+nextUrl);
    }
    if (data == null) {
      throw new RuntimeException(
          "Must mock data  with ContentLoaderTester.mockNextResponse(data) before requesting it");
    }
    sleep();
    String t = data;
    data = null;
    return t;
  }
  public void shutdown() {

  }
}
