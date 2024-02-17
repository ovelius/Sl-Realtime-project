package net

import dagger.Component
import dagger.Module
import dagger.Provides
import org.apache.http.HttpEntity
import org.apache.http.HttpResponse
import org.apache.http.client.methods.CloseableHttpResponse
import org.apache.http.client.methods.HttpGet
import org.apache.http.impl.client.HttpClients
import org.apache.http.impl.conn.PoolingHttpClientConnectionManager
import org.apache.http.pool.PoolStats
import org.apache.http.util.EntityUtils
import java.net.URI


typealias HttpLoader = (@JvmSuppressWildcards URI) -> String
typealias HttpBytesLoader = (@JvmSuppressWildcards URI) -> ByteArray

@Module
class HttpClientModule {

    private var connectionManager: PoolingHttpClientConnectionManager? = null
    init {
        connectionManager = PoolingHttpClientConnectionManager()
        connectionManager!!.defaultMaxPerRoute = 30
        connectionManager!!.maxTotal = 30
    }

    private fun getData(uri : URI) : CloseableHttpResponse {
        val client = HttpClients.custom().setConnectionManager(connectionManager).build()
        val httpGet = HttpGet(uri)
        return client.execute(httpGet)
    }

    private fun checkStatusCode(uri : URI, response : CloseableHttpResponse) {
        val statusCode: Int = response.statusLine.statusCode
        check(200 == statusCode) {
            "Failed to load $uri statusCode: $statusCode"
        }
    }

    private val httpGet: HttpLoader = {
        var response : CloseableHttpResponse? = null
        try {
            response = getData(it)
            checkStatusCode(it, response)
            val data = EntityUtils.toString(response.entity)
            data
        } finally {
            response?.close()
        }
    }

    private val httpBytesGet: HttpBytesLoader = {
        var response : CloseableHttpResponse? = null
        try {
            response = getData(it)
            checkStatusCode(it, response)
            val data = EntityUtils.toByteArray(response.entity)
            data
        } finally {
            response?.close()
        }
    }

    @Provides
    fun httpGetFunction() : HttpLoader {
        return httpGet
    }

    @Provides
    fun httpBytesGetFunction() : HttpBytesLoader {
        return httpBytesGet
    }

    @Provides
    fun getPoolStats() : PoolStats {
        return connectionManager!!.totalStats
    }
}

@Component(modules = [HttpClientModule::class])
interface HttpClient {
    fun getHttpLoader() : HttpLoader
}