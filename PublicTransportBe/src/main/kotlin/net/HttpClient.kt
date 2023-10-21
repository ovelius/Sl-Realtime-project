package net

import dagger.Component
import dagger.Module
import dagger.Provides
import org.apache.http.HttpResponse
import org.apache.http.client.methods.HttpGet
import org.apache.http.impl.client.HttpClients
import org.apache.http.impl.conn.PoolingHttpClientConnectionManager
import org.apache.http.util.EntityUtils
import java.net.URI


typealias HttpLoader = (@JvmSuppressWildcards URI) -> String

@Module
class HttpClientModule {

    private var connectionManager: PoolingHttpClientConnectionManager? = null
    init {
        connectionManager = PoolingHttpClientConnectionManager()
        connectionManager!!.defaultMaxPerRoute = 30
    }

    val httpGet: HttpLoader = {
        val client = HttpClients.custom().setConnectionManager(connectionManager).build()
        val httpGet = HttpGet(it)
        val response: HttpResponse = client.execute(httpGet)
        val statusCode: Int = response.statusLine.statusCode
        val data = EntityUtils.toString(response.entity)
        check(200 == statusCode) {
            "Failed to load $it statusCode: $statusCode \n data: \n $data"
        }
        data
    }

    @Provides
    fun httpGetFunction() : HttpLoader {
        return httpGet
    }
}

@Component(modules = [HttpClientModule::class])
interface HttpClient {
    fun getHttpLoader() : HttpLoader
}