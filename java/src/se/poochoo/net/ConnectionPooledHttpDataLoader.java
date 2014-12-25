package se.poochoo.net;

import java.io.IOException;
import java.net.URI;

import org.apache.http.HttpResponse;
import org.apache.http.client.methods.HttpGet;
import org.apache.http.impl.client.CloseableHttpClient;
import org.apache.http.impl.client.HttpClients;
import org.apache.http.impl.conn.PoolingHttpClientConnectionManager;
import org.apache.http.pool.PoolStats;
import org.apache.http.util.EntityUtils;

import se.locutus.util.Debug;
import se.poochoo.Statistics;

import com.google.common.base.Function;
import com.google.common.base.Preconditions;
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
      Preconditions.checkState(
          response.getStatusLine().getStatusCode() == 200,
          "HTTP ResponseCode = %s, loading %s",
          response.getStatusLine().getStatusCode(),
          URL);
      String data = EntityUtils.toString(response.getEntity());
      Statistics.report(getClass(), "HttpDataLoadedSuccessfully");
      return data;
    } catch (IOException e) {
      Statistics.report(getClass(), "HttpDataLoadFailure");
      throw new RuntimeException(e);
    }
  }

  public PoolStats getStats() {
    return connectionManager.getTotalStats();
  }
}
