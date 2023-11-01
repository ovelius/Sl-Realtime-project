package net

import dagger.Component
import dagger.Module
import dagger.Provides
import org.apache.http.HttpEntity
import org.apache.http.HttpResponse
import org.apache.http.client.methods.HttpGet
import org.apache.http.impl.client.HttpClients
import org.apache.http.impl.conn.PoolingHttpClientConnectionManager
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
    }

    fun getData(uri : URI) : HttpEntity {
        val client = HttpClients.custom().setConnectionManager(connectionManager).build()
        val httpGet = HttpGet(uri)
        val response: HttpResponse = client.execute(httpGet)
        val statusCode: Int = response.statusLine.statusCode
        check(200 == statusCode) {
            "Failed to load $uri statusCode: $statusCode"
        }
        return response.entity
    }

    val httpGet: HttpLoader = {
        val entity = getData(it)
        val data = EntityUtils.toString(entity)
        data
    }

    val httpBytesGet: HttpBytesLoader = {
        val entity = getData(it)
        val data = EntityUtils.toByteArray(entity)
        data
    }

    @Provides
    fun httpGetFunction() : HttpLoader {
        return httpGet
    }

    @Provides
    fun httpBytesGetFunction() : HttpBytesLoader {
        return httpBytesGet
    }
}

@Component(modules = [HttpClientModule::class])
interface HttpClient {
    fun getHttpLoader() : HttpLoader
}