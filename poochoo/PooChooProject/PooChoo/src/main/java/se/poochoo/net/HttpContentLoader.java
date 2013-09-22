package se.poochoo.net;

import com.google.protobuf.InvalidProtocolBufferException;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;

import org.apache.http.HttpEntity;
import org.apache.http.HttpResponse;
import org.apache.http.NameValuePair;
import org.apache.http.client.entity.UrlEncodedFormEntity;
import org.apache.http.entity.ByteArrayEntity;
import org.apache.http.client.methods.HttpPost;
import org.apache.http.impl.client.DefaultHttpClient;
import org.apache.http.message.BasicNameValuePair;
import org.apache.http.protocol.HTTP;

import se.poochoo.proto.Messages;

public class HttpContentLoader {
    private static final String REMOTE_URL = "http://anka.locutus.se/F";
    private DefaultHttpClient httpClient;

    public HttpContentLoader() {
        httpClient = new DefaultHttpClient();
        httpClient.getParams().setBooleanParameter(
                "http.protocol.handle-redirects", false);
        httpClient.setCookieStore(null);
        httpClient.setCookieSpecs(null);
        httpClient.getParams().setBooleanParameter(
                "http.protocol.reject-relative-redirect", false);
    }

    public Messages.SmartResponse sendRequest(Messages.SmartRequest request, long timeoutMillis) {
        HashMap<String, String> arguments = new HashMap<String, String>();
        String responseData = postToUrl(REMOTE_URL, request.toByteArray());
        try {
            return Messages.SmartResponse.parseFrom(responseData.getBytes());
        } catch (InvalidProtocolBufferException e) {
            return null;
        }
    }

    private  String postToUrl(String url, byte[] bytes){
        try{
            HttpPost httpost = new HttpPost(url);
            ByteArrayEntity entity  = new ByteArrayEntity(bytes);
            httpost.setEntity(entity);
            httpost.setHeader("Content-type", "application/octet-stream");
            HttpResponse response = httpClient.execute(httpost);
            HttpEntity responseEntity = response.getEntity();
            String data = null;
            if (entity != null) {
                data = org.apache.http.util.EntityUtils.toString(entity);
                entity.consumeContent();
            }
            return data;
        } catch (Exception e)  {
            e.printStackTrace();
            return null;
        }
    }


    public void shutdown() {
        httpClient.getConnectionManager().shutdown();
    }
}
