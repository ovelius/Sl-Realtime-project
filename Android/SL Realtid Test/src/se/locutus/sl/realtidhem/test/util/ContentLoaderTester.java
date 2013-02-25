package se.locutus.sl.realtidhem.test.util;

import java.util.Map;

import se.locutus.sl.realtidhem.util.ContentLoader;

public class ContentLoaderTester extends ContentLoader {

  private static String data = null;

  public static void mockNextResponse(String response) {
    data = response;
  }

  @Override
  public String postToUrl(String url, Map<String, String> parameters) {
    if (data == null) {
      throw new RuntimeException("Must mock data mockNextResponse(data) before requesting it");
    }
    String t = data;
    data = null;
    return t;
  }

  @Override
  public String loadUrl(String url) {
    if (data == null) {
      throw new RuntimeException(
          "Must mock data  with ContentLoaderTester.mockNextResponse(data) before requesting it");
    }
    String t = data;
    data = null;
    return t;
  }
  public void shutdown() {

  }
}
