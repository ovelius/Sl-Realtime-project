import se.locutus.proto.Ng
import java.sql.Connection
import javax.inject.Inject
import javax.inject.Provider


class MainHandler @Inject constructor(val connectionProvider : Provider<Connection>) {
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