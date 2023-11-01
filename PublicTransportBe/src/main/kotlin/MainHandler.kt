import com.google.common.base.Predicates
import com.google.common.base.Ticker
import com.google.common.cache.Cache
import com.google.common.cache.CacheBuilder
import com.google.common.cache.CacheLoader
import com.google.common.cache.LoadingCache
import com.google.protobuf.ByteString
import db.DepartureMetaData
import db.StopPosition
import departures.*
import mu.KLogging
import net.HttpBytesLoader
import net.HttpLoader
import se.locutus.proto.Ng
import se.locutus.proto.Ng.OperatorConfig
import se.locutus.proto.Ng.ResponseData
import se.locutus.proto.Ng.StopData
import se.locutus.proto.Ng.WidgetLoadResponseData
import se.locutus.reportException
import se.locutus.reportStat
import java.net.URI
import java.net.URLEncoder
import java.sql.Connection
import java.time.Clock
import java.time.Duration
import javax.inject.Inject
import javax.inject.Provider


class MainHandler @Inject constructor(val connectionProvider : Provider<Connection>,
                                      val departureCache : DepartureCache,
                                      val clock: Clock,
                                      val httpLoader : HttpLoader,
                                      val httpBytesLoader: HttpBytesLoader,
                                      ticker: Ticker,
                                      val configProvider: ConfigProvider) {

    companion object: KLogging()

    val positionCache : Cache<String, StopPosition> = CacheBuilder.newBuilder()
        .expireAfterAccess(Duration.ofHours(
            configProvider.readIntValueOrDefault("position_expire_hours", 6)
                .toLong()))
        .ticker(ticker)
        .build()
    val metaDataCache : LoadingCache<String, DepartureMetaData> = CacheBuilder.newBuilder()
        .expireAfterAccess(Duration.ofHours(configProvider.readIntValueOrDefault("metadata_cache_expire_hours",24)
            .toLong()))
        .ticker(ticker)
        .build(
             object : CacheLoader<String, DepartureMetaData>() {
                override fun load(key: String): DepartureMetaData {
                    return DepartureMetaData(key, connectionProvider.get())
                }
            });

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
        if (req.hasSetDepatureMetaData()) {
            handleSetStopMetaData(req.setDepatureMetaData)
        }

        return responseData.build()
    }

    private fun handleStopSearch(req: Ng.StopSearchRequest) : Ng.StopSearchResponse {
        val url = stopSearchUrl(URLEncoder.encode(req.query, "UTF-8"))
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

    private fun handleSetStopMetaData(request : Ng.SetDepartureMetaData) {
        check(request.hasDepartureData()) { "Missing departureData? Was $request" }

        val departureData = request.departureData
        val key = fallBackMetaDataKey(departureData.operator, departureData.trafficType)

        val metaData = DepartureMetaData(key, connectionProvider.get())

        metaData.data = metaData.data.toBuilder().setColor(departureData.color).build()
        metaData.updateOrPersist(connectionProvider.get())
    }

    private fun handleStopLoadData(request : Ng.StopDataRequest, response : ResponseData.Builder) {
        val site = request.site.strSiteId
        check(site.isNotEmpty()) { "Missing SiteId!" }

        val filterPredicate = FilterPredicate(request)
        val cacheExpiredPredicate = CacheExpiredPredicate(configProvider, clock, filterPredicate)
        val departures = departureCache.get(request.site, cacheExpiredPredicate)

        if (!filterPredicate.isInitialized()) {
            val fromCache =  positionCache.getIfPresent(site)
            val allDep = response.allDepaturesResponseBuilder
            if (fromCache?.persisted == true) {
                // TODO: Handle if not in cache?
                allDep.setStopData(fromCache.toStopData())
            }
            val addedSet = mutableSetOf<String>()
            for (dep in departures.departures) {
                val name = dep.getCanonicalName()
                if (addedSet.contains(name)) {
                    continue
                }
                val operator = configProvider.operatorConfigs[dep.operatorEnum]
                if (operator != null) {
                    response.addOperatorConfig(validateAndLoadOperatorConfig(operator))
                } else {
                    reportStat("missing_operator_config_${dep.operatorEnum}")
                }
                allDep.addDepatureData(dep.toDepartureData(metaDataCache))
                addedSet.add(name)
            }
            return
        }

        response.setLoadResponse(createWidgetLoadResponse(
            departures.departures.filter { filterPredicate.test(it) }
        ))
    }

    private fun createWidgetLoadResponse(data : List<SingleDepartureData>) : WidgetLoadResponseData {
        val builder = WidgetLoadResponseData.newBuilder()

        if (data.isNotEmpty()) {
            val firstItem = data[0]
            builder
                .setTrafficType(data[0].trafficType)
                .setLine1(firstItem.getCanonicalName())
                .setColor(firstItem.getColor(metaDataCache))
                .setMinutes(firstItem.computeMinuteString(clock))

            val line2 = StringBuilder()
            for (i in 1..<data.size) {
                if (i > 4) break
                line2.append("${data[i].getCanonicalName()} ${data[i].computeMinuteString(clock)}")
                if (i != data.size - 1 && i != 4) {
                    line2.append(",  ")
                }
            }
            builder.setLine2(line2.toString())
        }

        return builder.build()
    }

    private fun validateAndLoadOperatorConfig(config : OperatorConfig) : OperatorConfig {
        if (config.faviconBytesPng.isEmpty && config.faviconUrl.isNotEmpty()) {
            val isPng = config.faviconUrl.endsWith(".png", ignoreCase = true)
            try {
                val data = httpBytesLoader(URI.create(config.faviconUrl))
                return config.toBuilder().setFaviconBytesPng(ByteString.copyFrom(data)).build()
            } catch (e : Exception) {
                reportException(e)
            }
        }
        return config
    }
}