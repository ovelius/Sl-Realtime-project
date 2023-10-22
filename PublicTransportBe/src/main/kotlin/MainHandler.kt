import com.google.common.base.Predicates
import com.google.common.base.Ticker
import com.google.common.cache.Cache
import com.google.common.cache.CacheBuilder
import db.StopPosition
import departures.DepartureCache
import departures.createStopPositionFromResRobotData
import departures.fromJsonToResRobotStopData
import departures.stopSearchUrl
import mu.KLogging
import net.HttpLoader
import se.locutus.proto.Ng
import se.locutus.proto.Ng.ResponseData
import se.locutus.reportStat
import java.sql.Connection
import java.time.Duration
import javax.inject.Inject
import javax.inject.Provider


class MainHandler @Inject constructor(val connectionProvider : Provider<Connection>,
                                      val departureCache : DepartureCache,
                                      val httpLoader : HttpLoader, ticker: Ticker) {

    companion object: KLogging()

    val positionCache : Cache<String, StopPosition> = CacheBuilder.newBuilder()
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

        if (req.hasStopSearchRequest()) {
            responseData.setStopSearchResponse(handleStopSearch(req.stopSearchRequest))
        }
        if (req.hasStopDataRequest()) {
            handleStopLoadData(req.stopDataRequest, responseData)
        }

        return responseData.build()
    }

    private fun handleStopSearch(req: Ng.StopSearchRequest) : Ng.StopSearchResponse {
        val url = stopSearchUrl(req.query)
        val data = fromJsonToResRobotStopData(httpLoader(url))
        val response = Ng.StopSearchResponse.newBuilder()

        for (stop in data.stopLocationOrCoordLocation) {
            if (stop.StopLocation == null) {
                continue
            }

            val newStop = createStopPositionFromResRobotData(stop.StopLocation)
            val existingStop = ensureStopExists(newStop)

            check(existingStop.persisted) { "Should get a persisted stop.."}

            if (existingStop.maybeUpdateWithInfoFrom(newStop)) {
                existingStop.updateToDb(connectionProvider.get())
            }

            response.addStopData(existingStop.toStopData())
        }
        return response.build()
    }

    private fun ensureStopExists(transient: StopPosition) : StopPosition {
        val sid = transient.sid
        val fromCache =  positionCache.getIfPresent(sid)
        // Data is in cache, good.
        if (fromCache != null) {
            return fromCache
        }
        val fromDb = StopPosition(sid, connectionProvider.get())
        val result = if (fromDb.persisted) fromDb else transient
        // Store new in db.
        if (!result.persisted) {
            transient.persistToDb(connectionProvider.get())
        }
        // Put in cache.
        positionCache.put(sid, result)
        return result
    }

    private fun handleStopLoadData(request : Ng.StopDataRequest, response : ResponseData.Builder) {
        val site = request.site.strSiteId
        check(site.isNotEmpty()) { "Missing SiteId!" }

        // TODO: Replace with smarter caching function.
        val allDep = response.allDepaturesResponseBuilder
        val departures = departureCache.get(request.site, Predicates.alwaysTrue())

        for (dep in departures.departures) {
            allDep.addDepatureData(dep.toDepartureData())
        }
    }
}