import com.google.common.base.Ticker
import com.google.common.cache.Cache
import com.google.common.cache.CacheBuilder
import com.google.common.cache.CacheLoader
import com.google.common.cache.LoadingCache
import com.google.protobuf.ByteString
import db.OperatorConfigDb
import db.StopPosition
import db.addPlaceHolderMetaData
import departures.*
import departures.DepartureData
import mu.KLogging
import net.HttpBytesLoader
import net.HttpLoader
import net.sf.image4j.codec.ico.ICODecoder
import se.locutus.proto.Ng
import se.locutus.proto.Ng.*
import se.locutus.reportException
import se.locutus.reportStat
import java.awt.image.BufferedImage
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.net.URI
import java.net.URLEncoder
import java.sql.Connection
import java.time.Clock
import java.time.Duration
import java.util.function.Function
import javax.imageio.ImageIO
import javax.inject.Inject
import javax.inject.Provider
import javax.inject.Singleton
import kotlin.math.max


typealias RequestHandlerFunction = (@JvmSuppressWildcards Ng.RequestData) -> Ng.ResponseData

class MainHandler @Inject constructor(val connectionProvider : Provider<Connection>,
                                      val departureCache : DepartureCache,
                                      val clock: Clock,
                                      val httpLoader : HttpLoader,
                                      val httpBytesLoader: HttpBytesLoader,
                                      ticker: Ticker,
                                      val configProvider: ConfigProvider) : RequestHandlerFunction {

    companion object: KLogging()

    val positionCache : Cache<String, StopPosition> = CacheBuilder.newBuilder()
        .expireAfterAccess(Duration.ofHours(
            configProvider.readIntValueOrDefault("position_expire_hours", 2)
                .toLong()))
        .ticker(ticker)
        .build()
    val operatorConfigCache : LoadingCache<ResRobotOperatorEnum, OperatorConfigDb> = CacheBuilder.newBuilder()
        .expireAfterAccess(Duration.ofHours(configProvider.readIntValueOrDefault("operator_config_cache_expire_hours",12)
            .toLong()))
        .ticker(ticker)
        .build(
             object : CacheLoader<ResRobotOperatorEnum, OperatorConfigDb>() {
                override fun load(key: ResRobotOperatorEnum): OperatorConfigDb {
                    return withConnection {
                        OperatorConfigDb(key, it)
                    }
                }
            });

    override fun invoke(req: RequestData): ResponseData {
        return handleRequest(req)
    }

    fun handleRequest(req : Ng.RequestData) : Ng.ResponseData {
        val responseData = Ng.ResponseData.newBuilder()
            .setResponseHeader(Ng.ResponseHeader.newBuilder().setId(req.requestHeader.id))
        try {
            handleRequestInternal(req, responseData)
        } catch (e : Exception) {
            reportException(e)
            responseData.setErrorResponse(Ng.LoadErrorResponse.newBuilder().setMessage(e.toString()))
        }
        return responseData.build()
    }

    fun handleRequestInternal(req : Ng.RequestData, responseData : Ng.ResponseData.Builder) {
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
                withConnection { existingStop.updateToDb(it)}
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
        val fromDb = withConnection{StopPosition(sid, it)}
        val result = if (fromDb.persisted) fromDb else transient
        // Store new in db.
        if (!result.persisted) {
            withConnection { transient.persistToDb(it) }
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
        val fromDb = withConnection{StopPosition(sid, it)}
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

        val operatorConfig = withConnection { OperatorConfigDb(departureData.operator, it) }

        if (!operatorConfig.persisted) {
            reportStat("cant_update_config_doesnt_exist_${departureData.operator}")
            return
        }

        val newConfig = operatorConfig.data.toBuilder().putDepartureMetadata(
            key,
            Ng.TrafficMetaData.newBuilder().setColor(departureData.color).build()
        )

        refreshConfig(operatorConfig, newConfig.build())
    }

    private fun refreshConfig(operatorConfigDb: OperatorConfigDb, data : OperatorConfig) {
        operatorConfigDb.data = data
        withConnection {
          operatorConfigDb.updateOrPersist(it)
          operatorConfigCache.put(operatorConfigDb.key, operatorConfigDb)
        }
    }

    private fun isLegacyRequest(request: StopDataRequest) : Boolean {
        return request.site.strSiteId.isEmpty() && request.siteId != 0L
    }

    private fun handleStopLoadData(request : Ng.StopDataRequest, response : ResponseData.Builder) {
        var site = request.site
        if (isLegacyRequest(request)) {
            val legacySite = request.siteId
            reportStat("LegacySiteHandled")
            val newSite = configProvider.legacyMapping(legacySite)
            if (newSite != null) {
                site = SiteId.newBuilder().setStrSiteId(newSite).build()
            } else {
                reportStat("legacy_request_unmapped_stop_$legacySite")
                response.setLoadResponse(legacyHintResponse())
                return
            }
        }
        check(site.strSiteId.isNotEmpty()) { "Missing SiteId!" }

        val filterPredicate = FilterPredicate(request)
        val cacheExpiredPredicate = if (filterPredicate.isInitialized())
            CacheExpiredPredicate(configProvider, clock, filterPredicate) else null
        val departures = departureCache.get(site, cacheExpiredPredicate)

        if (cacheExpiredPredicate == null) {
            addAllDeparturesResponse(site, departures, response)
            return
        }

        val stopData =  positionCache.getIfPresent(site.strSiteId)
        // Could be a good time to discover new stop departures.
        if (stopData != null && stopData.inMemoryDepartures.isNotEmpty()) {
            val cached = stopData.inMemoryDepartures
            val departureList = mutableListOf<Ng.DepartureData>()
            for (departure in departures.departures) {
                if (!cached.containsKey(departure.getCanonicalName())) {
                    departureList.add(departure.toDepartureData(operatorConfigCache, configProvider))
                }
            }
            if (departureList.isNotEmpty()) {
                withConnection { stopData.maybeUpdateDepartures(it, departureList) }
            }
        }

        response.setLoadResponse(createWidgetLoadResponse(
            request,
            departures.departures.filter { filterPredicate.test(it) }
        ))
    }

    private fun addAllDeparturesResponse(site: SiteId, departures : DepartureData, response : ResponseData.Builder) {
        val stopData =  getStopPositionFromCacheOrDb(site.strSiteId)
        val allDep = response.allDepaturesResponseBuilder
        val addedSet = mutableSetOf<String>()
        val addedOperatorsSet = mutableSetOf<Ng.ResRobotOperatorEnum>()
        val departureList = mutableListOf<Ng.DepartureData>()

        for (dep in departures.departures) {
            val data = dep.toDepartureData(operatorConfigCache, configProvider)
            departureList.add(data)
        }

        if (stopData != null) {
            allDep.setStopData(stopData.toStopData())
            withConnection {
                for (dep in stopData.getAllDepartures(it)) {
                    departureList.add(dep.value)
                }
                // StopData should have recent departures cached, good idea to update with any new data.
                stopData.maybeUpdateDepartures(it, departureList)
            }
        }

        departureList.sortBy { it.canonicalName }

        for (dep in departureList) {
            val name = dep.getCanonicalName()
            if (addedSet.contains(name)) {
                continue
            }
            val operator = operatorConfigCache[dep.operator]
            val url = operator.data.faviconUrl.ifEmpty { configProvider.operatorIconUrl(dep.operator) }
            if (url?.isNotEmpty() == true) {
                if (!addedOperatorsSet.contains(dep.operator)) {
                    val config = validateAndLoadOperatorConfig(operator, url)
                    check(config.operator == dep.operator) { "Returned with incorrect operator!"}
                    response.addOperatorConfig(config)
                    addedOperatorsSet.add(dep.operator)
                }
            } else if (dep.operator != ResRobotOperatorEnum.UKNOWN_OPERATOR ){
                reportStat("missing_operator_config_${dep.operator}")
            }
            allDep.addDepatureData(dep)
            addedSet.add(name)
        }
    }

    fun legacyHintResponse() : WidgetLoadResponseData {
        return WidgetLoadResponseData.newBuilder()
            .setLine1("Äldre konfig - fixa mig!")
            .setLine2("Du kan behöva konfigurera om denna hållplats för att den ska fungera korrekt!")
            .build()
    }

    private fun createWidgetLoadResponse(request: StopDataRequest, inputData : List<SingleDepartureData>) : WidgetLoadResponseData {
        val maxItemInResponse = configProvider.readIntValueOrDefault("items_to_render_in_response", 4)
        val cutoffMinutes = configProvider.readIntValueOrDefault("minutes_too_far", 80)

        val data = inputData.sortedBy { secondsUntilDeparture(clock, it) }
        val builder = WidgetLoadResponseData.newBuilder()

        if (data.isNotEmpty()) {
            val firstItem = data[0]
            builder
                .setTrafficType(data[0].trafficType)
                .setSeconds(secondsUntilDeparture(clock, firstItem).toInt())
                .setLine1(firstItem.getCanonicalName())
                .setColor(firstItem.getColor(operatorConfigCache, configProvider))
                .setMinutes(firstItem.computeMinuteString(clock))

            val line2 = StringBuilder()
            for (i in 1..<data.size) {
                if (i > maxItemInResponse) break
                val minutesLeft = secondsUntilDeparture(clock, data[i]) / 60
                if (minutesLeft > cutoffMinutes) continue
                line2.append("${data[i].getCanonicalName()} ${data[i].computeMinuteString(clock)}")
                if (i != data.size - 1 && i != maxItemInResponse) {
                    line2.append(",  ")
                }
            }
            builder.setLine2(line2.toString())
        } else {
            if (isLegacyRequest(request)) {
                reportStat("no_departures_returned_legacy_config")
                return legacyHintResponse()
            }
            reportStat("no_departures_returned")
        }

        return builder.build()
    }

    fun icoBytesToPng(icoBytes : ByteArray) : ByteArray? {
        val image: List<BufferedImage> = ICODecoder.read(ByteArrayInputStream(icoBytes))
        val out = ByteArrayOutputStream()
        check(image.isNotEmpty()) { "Could not convert from ICO to PNG :("}
        ImageIO.write(image[0], "png", out)
        return out.toByteArray()
    }

    private fun validateAndLoadOperatorConfig(config : OperatorConfigDb,
        url : String) : OperatorConfig {

        val data = config.data
        if (data.faviconBytesPng.isEmpty || data.faviconUrl != url) {
            val isPng = url.contains(".png", ignoreCase = true)
            val isIco = url.contains(".ico", ignoreCase = true)
            check(isPng || isIco) {"Can only handle PNG/ICO files! Was $url for ${config.key}" }
            try {
                val httpData = httpBytesLoader(URI.create(url))
                val imageData = if (isIco) icoBytesToPng(httpData) else httpData
                val newConfig = addPlaceHolderMetaData(data).toBuilder().setFaviconBytesPng(ByteString.copyFrom(imageData))
                    .setOperator(config.key)
                    .setFaviconUrl(url)
                    .build()
                refreshConfig(config, newConfig)
                return newConfig
            } catch (e : Exception) {
                reportException(e)
            }
        }
        return config.data
    }

    fun<T> withConnection(op : (connect : Connection) -> T) : T {
        connectionProvider.get().use { it ->
            return op(it)
        }
    }

}