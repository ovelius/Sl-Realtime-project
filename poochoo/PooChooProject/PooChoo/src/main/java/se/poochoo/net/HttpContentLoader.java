package se.poochoo.net;

import android.util.Log;

import com.google.protobuf.InvalidProtocolBufferException;

import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;

import org.apache.http.HttpResponse;
import org.apache.http.entity.ByteArrayEntity;
import org.apache.http.client.methods.HttpPost;
import org.apache.http.impl.client.DefaultHttpClient;

import se.poochoo.proto.Messages;

public class HttpContentLoader {
    private static final String REMOTE_URL = "http://anka.locutus.se/F";
    private DefaultHttpClient httpClient;
    private HttpPost httpPost;

    public HttpContentLoader() {
        httpClient = new DefaultHttpClient();
        httpClient.getParams().setBooleanParameter(
                "http.protocol.handle-redirects", false);
        httpClient.setCookieStore(null);
        httpClient.setCookieSpecs(null);
        httpClient.getParams().setBooleanParameter(
                "http.protocol.reject-relative-redirect", false);
    }

    public Messages.SmartResponse sendRequest(Messages.SmartRequest request) {
        InputStream stream = postToUrl(REMOTE_URL, request.toByteArray());
        if (stream == null) {
            return null;
        }
        try {
            return Messages.SmartResponse.parseFrom(stream);
        } catch (InvalidProtocolBufferException e) {
            e.printStackTrace();
            return null;
        } catch (IOException e) {
            e.printStackTrace();
            return null;
        }
    }

    public Messages.UserFeedbackResponse sendFeedbackRequest(Messages.UserFeedbackRequest request) {
        InputStream stream = postToUrl(REMOTE_URL, request.toByteArray());
        if (stream == null) {
            return null;
        }
        try {
            return Messages.UserFeedbackResponse.parseFrom(stream);
        } catch (InvalidProtocolBufferException e) {
            e.printStackTrace();
            return null;
        } catch (IOException e) {
            e.printStackTrace();
            return null;
        }
    }

    private  InputStream postToUrl(String url, byte[] bytes){
        try{
            httpPost = new HttpPost(url);
            httpPost.setHeader("Content-type", "application/octet-stream");
            ByteArrayEntity entity = new ByteArrayEntity(bytes);
            httpPost.setEntity(entity);
            HttpResponse response = httpClient.execute(httpPost);
            httpPost = null;
            return response.getEntity().getContent();
        } catch (Exception e)  {
            e.printStackTrace();
            return null;
        }
    }

    public void abort() {
        try {
            if (httpPost != null) {
              httpPost.abort();
            }
        } catch (Exception e) {
            Log.e(getClass().toString(), "Unable to abort HTTP post", e);
        }
    }

    public void shutdown() {
        httpClient.getConnectionManager().shutdown();
    }
}
