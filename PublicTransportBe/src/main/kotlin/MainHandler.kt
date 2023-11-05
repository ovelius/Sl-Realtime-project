import com.google.common.base.Ticker
import com.google.common.cache.Cache
import com.google.common.cache.CacheBuilder
import com.google.common.cache.CacheLoader
import com.google.common.cache.LoadingCache
import com.google.protobuf.ByteString
import db.OperatorConfigDb
import db.StopPosition
import departures.*
import mu.KLogging
import net.HttpBytesLoader
import net.HttpLoader
import se.locutus.proto.Ng
import se.locutus.proto.Ng.OperatorConfig
import se.locutus.proto.Ng.ResRobotOperatorEnum
import se.locutus.proto.Ng.ResponseData
import se.locutus.proto.Ng.SiteId
import se.locutus.proto.Ng.WidgetLoadResponseData
import se.locutus.proto.OperatorConfigKt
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
    val operatorConfigCache : LoadingCache<ResRobotOperatorEnum, OperatorConfigDb> = CacheBuilder.newBuilder()
        .expireAfterAccess(Duration.ofHours(configProvider.readIntValueOrDefault("operator_config_cache_expire_hours",24)
            .toLong()))
        .ticker(ticker)
        .build(
             object : CacheLoader<ResRobotOperatorEnum, OperatorConfigDb>() {
                override fun load(key: ResRobotOperatorEnum): OperatorConfigDb {
                    return OperatorConfigDb(key, connectionProvider.get())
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

    private fun getStopPositionFromCacheOrDb(sid : String) : StopPosition? {
        val fromCache =  positionCache.getIfPresent(sid)
        if (fromCache != null) {
            return fromCache
        }
        val fromDb = StopPosition(sid, connectionProvider.get())
        if (fromDb.persisted) {
            positionCache.put(sid, fromDb)
            return fromDb
        }
        return null
    }

    private fun handleSetStopMetaData(request : Ng.SetDepartureMetaData) {
        check(request.hasDepartureData()) { "Missing departureData? Was $request" }

        val departureData = request.departureData
        val key = fallBackMetaDataKey(departureData.trafficType)

        val operatorConfig = OperatorConfigDb(departureData.operator, connectionProvider.get())

        val newConfig = operatorConfig.data.toBuilder().putDepartureMetadata(
            key,
            Ng.TrafficMetaData.newBuilder().setColor(departureData.color).build()
        )

        operatorConfig.data = newConfig.build()
        operatorConfig.updateOrPersist(connectionProvider.get())

        // Update cache!
        operatorConfigCache.put(departureData.operator, operatorConfig)
    }

    private fun handleStopLoadData(request : Ng.StopDataRequest, response : ResponseData.Builder) {
        var site = request.site
        if (site.strSiteId.isEmpty() && request.siteId != 0L) {
            val legacySite = request.siteId
            reportStat("LegacySiteHandled_$legacySite")
            val newSite = configProvider.legacyMapping(legacySite)
            site = SiteId.newBuilder().setStrSiteId(newSite).build()
        }
        check(site.strSiteId.isNotEmpty()) { "Missing SiteId!" }

        val filterPredicate = FilterPredicate(request)
        val cacheExpiredPredicate = CacheExpiredPredicate(configProvider, clock, filterPredicate)
        val departures = departureCache.get(site, cacheExpiredPredicate)

        if (!filterPredicate.isInitialized()) {
            val stopData =  getStopPositionFromCacheOrDb(site.strSiteId)
            val allDep = response.allDepaturesResponseBuilder
            val addedSet = mutableSetOf<String>()
            val addedOperatorsSet = mutableSetOf<Ng.ResRobotOperatorEnum>()
            val departureList = mutableListOf<Ng.DepartureData>()

            for (dep in departures.departures) {
                val data = dep.toDepartureData(operatorConfigCache)
                departureList.add(data)
            }

            if (stopData != null) {
                allDep.setStopData(stopData.toStopData())
                for (dep in stopData.getAllDepartures(connectionProvider.get())) {
                    departureList.add(dep.value)
                }
            }

            departureList.sortBy { it.canonicalName }

            for (dep in departureList) {
                val name = dep.getCanonicalName()
                if (addedSet.contains(name)) {
                    continue
                }
                val operator = configProvider.operatorConfigs[dep.operator]
                if (operator != null) {
                    if (!addedOperatorsSet.contains(operator.operator)) {
                        response.addOperatorConfig(validateAndLoadOperatorConfig(operator))
                        addedOperatorsSet.add(operator.operator)
                    }
                } else if (dep.operator != ResRobotOperatorEnum.UKNOWN_OPERATOR ){
                    reportStat("missing_operator_config_${dep.operator}")
                }
                allDep.addDepatureData(dep)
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
                .setColor(firstItem.getColor(operatorConfigCache))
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
                check(isPng) {"Can only handle PNG icons right now" }
                val data = httpBytesLoader(URI.create(config.faviconUrl))
                return config.toBuilder().setFaviconBytesPng(ByteString.copyFrom(data)).build()
            } catch (e : Exception) {
                reportException(e)
            }
        }
        return config
    }
}