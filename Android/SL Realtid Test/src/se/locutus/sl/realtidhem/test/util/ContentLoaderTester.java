package se.locutus.sl.realtidhem.test.util;

import java.util.Map;

import org.json.JSONException;
import org.json.JSONObject;

import android.webkit.URLUtil;

import se.locutus.sl.realtidhem.service.UdpProtoSocket;
import se.locutus.sl.realtidhem.util.ContentLoader;
import se.locutus.proto.Messages.ResponseData;

public class ContentLoaderTester extends ContentLoader {

  private static String data = null;
  private static long responseTime = 0;
  private static String lastUrl = null;

  private static ResponseData responseDataFromJson(JSONObject o) throws JSONException {
    ResponseData.Builder responseData = ResponseData.newBuilder()
        .setId(99)
        .setLine1(o.getString("line1"))
        .setLine2(o.getString("line2"))
        .setMinutes(o.getString("min"));
    return responseData.build();
  }

  public static void mockNextResponse(String response) {
    data = response;
    try {
      JSONObject jsonData = new JSONObject(data);
      UdpProtoSocket.addResponseForTest(responseDataFromJson(jsonData));
    } catch (JSONException e) {
      System.err.println("Invalid/unconvertable JSON: " + data);
      e.printStackTrace();
    }
  }
  public static String getLastUrl() {
    return lastUrl;
  }
  public static void clearNextResponseForTest() {
    data = null;
  }
  public static void setResponseTime(long time) {
    responseTime = time;
  }

  private void sleep() {
    try {
      Thread.sleep(responseTime);
    } catch (InterruptedException e) {
      e.printStackTrace();
    }
  }

  private void preCheck(String url) {
    if (!URLUtil.isValidUrl(url)) {
      throw new RuntimeException("URL is not valid" + url);
    }
    if (data == null) {
      throw new RuntimeException("Must mock data mockNextResponse(data) before requesting it");
    }
  }

  @Override
  public String postToUrl(String url, Map<String, String> parameters) {
    preCheck(url);
    lastUrl = url;
    sleep();
    String t = data;
    data = null;
    return t;
  }

  @Override
  public String loadUrl(String url) {
    preCheck(url);
    lastUrl = url;
    sleep();
    String t = data;
    data = null;
    return t;
  }

  public void shutdown() {

  }
}
