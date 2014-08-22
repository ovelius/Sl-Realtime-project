package se.poochoo.net;

import java.io.IOException;
import java.net.URI;

import org.apache.http.HttpResponse;
import org.apache.http.client.methods.HttpGet;
import org.apache.http.impl.client.CloseableHttpClient;
import org.apache.http.impl.client.HttpClients;
import org.apache.http.impl.conn.PoolingHttpClientConnectionManager;
import org.apache.http.util.EntityUtils;

import se.locutus.util.Debug;

import com.google.common.base.Function;
import com.google.inject.Inject;
import com.google.inject.Singleton;

/**
 * Fetches data for the specified url, uses connection pooling.
 */
@Singleton
public class ConnectionPooledHttpDataLoader implements Function<URI, String> {
  private final PoolingHttpClientConnectionManager connectionManager;

  @Inject
  public ConnectionPooledHttpDataLoader() {
    connectionManager = new PoolingHttpClientConnectionManager();
    connectionManager.setDefaultMaxPerRoute(10); // Just something.
  }

  @Override
  public String apply(URI URL) {
    try {
      CloseableHttpClient client = HttpClients.custom().setConnectionManager
          (connectionManager).build();
      HttpGet httpGet = new HttpGet(URL);
      Debug.printFormat(getClass(), "Loading %s", URL);
      HttpResponse response = client.execute(httpGet);
      return EntityUtils.toString(response.getEntity());
    } catch (IOException e) {
      throw new RuntimeException(e);
    }
  }
}
