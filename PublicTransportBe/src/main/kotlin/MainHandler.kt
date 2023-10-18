import com.google.common.base.Ticker
import com.google.common.cache.Cache
import com.google.common.cache.CacheBuilder
import db.StopPosition
import se.locutus.proto.Ng
import java.sql.Connection
import java.time.Duration
import javax.inject.Inject
import javax.inject.Provider


class MainHandler @Inject constructor(val connectionProvider : Provider<Connection>,
    ticker: Ticker) {

    private val cache : Cache<String, StopPosition> = CacheBuilder.newBuilder()
        .expireAfterAccess(Duration.ofHours(6))
        .ticker(ticker)
        .build()

    fun handleRequest(req : Ng.RequestData) : Ng.ResponseData {

        val responseData = Ng.ResponseData.newBuilder()
            .setResponseHeader(Ng.ResponseHeader.newBuilder().setId(req.requestHeader.id))

        if (req.pingRequest.localTimestampMillis > 0) {
            responseData.setPingResponse(
                Ng.PingRequestResponse.newBuilder().setLocalTimestampMillis(
                req.pingRequest.localTimestampMillis
            ))
        }

        return responseData.build()
    }
}