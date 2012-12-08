package se.locutus.sl.realtidhem;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;


import org.apache.http.HttpEntity;
import org.apache.http.HttpResponse;
import org.apache.http.NameValuePair;
import org.apache.http.client.entity.UrlEncodedFormEntity;
import org.apache.http.client.methods.HttpGet;
import org.apache.http.client.methods.HttpPost;
import org.apache.http.impl.client.DefaultHttpClient;
import org.apache.http.message.BasicNameValuePair;
import org.apache.http.protocol.HTTP;


public class ContentLoader {
	
  			
	private DefaultHttpClient httpclient; 

	
	
	public String postToUrl(String url,boolean saveData, boolean getLocation, Map<String,String> parameters){
		try{
		//	System.out.println("ContentLoader: Started POSTing ** "+url);
		 HttpPost httpost = new HttpPost(url);
		 
		 List <NameValuePair> nvps = new ArrayList <NameValuePair>();
		 for( Entry<String,String> entry : parameters.entrySet()) {
			 nvps.add(new BasicNameValuePair(entry.getKey(),entry.getValue()));
		 }
		 
		   httpost.setEntity(new UrlEncodedFormEntity(nvps, HTTP.UTF_8));
  	       HttpResponse response = httpclient.execute(httpost);
           HttpEntity entity = response.getEntity();

           String data= null;
           
           if (entity != null) {  
        	   if( saveData ) {
		    		data = org.apache.http.util.EntityUtils.toString(entity);
		    	} else if( getLocation ) {
		    		data = response.getHeaders("Location")[0].getValue();
		    	}
               entity.consumeContent();
           }	        
	     
           
           return data;
		} catch (Exception e)  { e.printStackTrace(); }
			return null;
	}
	
	
	public String loadUrl(String url, boolean saveData, boolean getLocation) {
		try{
			//System.out.println("ContentLoader: Started loading ** "+url);
			HttpGet httpget = new HttpGet(url);
		    HttpResponse response = httpclient.execute(httpget);
		    HttpEntity entity = response.getEntity();
		    
		    String data=null;
		    
		    if (entity != null) {
		    	if( saveData ) {
		    		data = org.apache.http.util.EntityUtils.toString(entity);
		    	} else if( getLocation ) {
		    		data = response.getHeaders("Location")[0].getValue();
		    	}

	            entity.consumeContent();
	        }
		    
		    return data; 
	        
		} catch (Exception e)  { e.printStackTrace(); }
			return null;
	}
	
	public DefaultHttpClient getHttpClient() {
		return httpclient;
	}
	
	public ContentLoader(boolean cookies) {				
		httpclient = new DefaultHttpClient();
		httpclient.getParams().setBooleanParameter("http.protocol.handle-redirects", false);
		if( !cookies) {
			httpclient.setCookieStore(null);
			httpclient.setCookieSpecs(null);
		}
		httpclient.getParams().setBooleanParameter("http.protocol.reject-relative-redirect", false);
	}
	
	public void shutdown() {
		httpclient.getConnectionManager().shutdown();
	}
	

	
}
