import com.google.common.base.Ticker
import com.google.common.cache.Cache
import com.google.common.cache.CacheBuilder
import com.google.protobuf.ByteString
import db.OperatorConfigDb
import db.StopPosition
import db.addPlaceHolderMetaData
import db.queryByLocationBox
import departures.*
import departures.DepartureData
import main.ConfigProvider
import mu.KLogging
import net.HttpBytesLoader
import net.HttpLoader
import net.sf.image4j.codec.ico.ICODecoder
import se.locutus.*
import se.locutus.proto.Ng
import se.locutus.proto.Ng.*
import java.awt.image.BufferedImage
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.net.URI
import java.net.URLEncoder
import java.sql.Connection
import java.time.Clock
import java.time.Duration
import java.util.*
import java.util.concurrent.Executors
import java.util.concurrent.ScheduledExecutorService
import java.util.concurrent.ScheduledFuture
import java.util.concurrent.TimeUnit
import javax.imageio.ImageIO
import javax.inject.Inject
import javax.inject.Provider

typealias RequestHandlerFunction = (@JvmSuppressWildcards Ng.RequestData) -> Ng.ResponseData

val AUTO_FETCHER_FILTER: DeparturesFilter = Ng.DeparturesFilter.newBuilder()
        .addDepartures("STATIC_DUMMY_DEPARTURE").build()

class MainHandler @Inject constructor(val connectionProvider : Provider<Connection>,
                                      val departureCache : DepartureCache,
                                      val operatorConfigCache : OperatorConfigCache,
                                      val clock: Clock,
                                      val httpLoader : HttpLoader,
                                      val httpBytesLoader: HttpBytesLoader,
                                      ticker: Ticker,
                                      val configProvider: ConfigProvider
) : RequestHandlerFunction {

    val hourlyStatsCollector = HourlyStatsCollector(clock)
    val backendStatsCollector = HourlyStatsCollector(clock)

    companion object: KLogging()

    val positionCache : Cache<String, StopPosition> = CacheBuilder.newBuilder()
        .expireAfterAccess(Duration.ofHours(
            configProvider.readIntValueOrDefault("position_expire_hours", 1)
                .toLong()))
        .ticker(ticker)
        .build()

    private val positionSearchCache : Cache<String, StopSearchResponse> = CacheBuilder.newBuilder()
        .expireAfterAccess(Duration.ofSeconds(
            configProvider.readIntValueOrDefault("search_cache_expire_seconds", 120)
                .toLong()))
        .ticker(ticker)
        .build()

    val stopPopularity : Cache<String, Int> = CacheBuilder.newBuilder()
        .expireAfterAccess(Duration.ofMinutes(
            configProvider.readIntValueOrDefault("stop_popularity_expire_cache_minutes", 7)
                .toLong()))
        .ticker(ticker)
        .maximumSize(configProvider.readIntValueOrDefault("stop_popularity_max_size", 100).toLong())
        .build()

    private var scheduler : ScheduledExecutorService = Executors.newScheduledThreadPool(1)
    private var scheduledFuture : ScheduledFuture<*>? = null
    private val autoFetcherTask = Runnable {
        reportStat("auto_fetcher_running")

        val runSeconds = configProvider.readIntValueOrDefault("auto_fetcher_run_seconds", 0).toLong()
        if (runSeconds <= 0) {
            scheduledFuture?.cancel(false)
            scheduledFuture = null
            reportStat("auto_fetcher_cancelled")
            return@Runnable
        }
        val startTime = clock.instant()
        val stops = stopPopularity.asMap()

        if (stops.isEmpty()) {
            reportStat("auto_fetcher_no_stops")
        }

        for (key in stops.keys) {
            val req = StopDataRequest.newBuilder().setSite(SiteId.newBuilder().setStrSiteId(key))
                .setDeparturesFilter(AUTO_FETCHER_FILTER)
                .build()
            val builder = ResponseData.newBuilder()

            try {
                handleStopLoadData(req, builder, false)
            } catch (e :Exception) {
                reportException(e)
                reportStat("auto_fetcher_exception")
            }

            reportStat("auto_fetcher_loaded_stop")

            val secondsSpent = clock.instant().epochSecond - startTime.epochSecond
            if (secondsSpent >=  runSeconds) {
                reportStat("auto_fetcher_overtime")
                return@Runnable
            }
        }
        reportStat("auto_fetcher_complete")
    }

    private fun maybeStartPeriodicFetching() {
        if (scheduledFuture == null) {
            val runSeconds = configProvider.readIntValueOrDefault("auto_fetcher_run_seconds", 0).toLong()
            if (runSeconds > 0) {
                reportStat("auto_fetcher_started_interval_${runSeconds}_seconds")
                synchronized(autoFetcherTask) {
                    if (scheduledFuture == null) {
                        scheduledFuture = scheduler.scheduleWithFixedDelay(
                            autoFetcherTask, runSeconds, runSeconds, TimeUnit.SECONDS)
                    }
                }
            }
        }
    }

    override fun invoke(req: RequestData): ResponseData {
        return handleRequest(req)
    }

    fun handleRequest(req : Ng.RequestData) : Ng.ResponseData {
        reportRequestVersion(req.requestHeader)
        val responseData = Ng.ResponseData.newBuilder()
            .setResponseHeader(Ng.ResponseHeader.newBuilder().setId(req.requestHeader.id))
        try {
            handleRequestInternal(req, responseData)
            reportRequest(false)
        } catch (e : Exception) {
            reportException(e)
            responseData.setErrorResponse(Ng.LoadErrorResponse.newBuilder().setMessage(e.toString()))
            reportRequest(true)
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

        reportStat(req.requestHeader.updateMode.toString(), "ClientUpdateMode")

        if (req.hasStopSearchRequest()) {
            responseData.setStopSearchResponse(handleStopSearch(req.stopSearchRequest))
        }
        if (req.hasStopDataRequest()) {
            val now = System.currentTimeMillis()
            handleStopLoadData(req.stopDataRequest, responseData)
            if (!req.stopDataRequest.departuresFilter.equals(AUTO_FETCHER_FILTER)) {
                hourlyStatsCollector.logRequest((System.currentTimeMillis() - now).toInt())
            }
        }
        if (req.hasSetDepatureMetaData()) {
            handleSetStopMetaData(req.setDepatureMetaData)
        }
    }

    private fun stopSearchAsCacheKey(req: StopSearchRequest) : String {
        check(req.lat != 0.0 || req.query.isNotEmpty()) {
            "Invalid StopSearchRequest"
        }
        if (req.lat != 0.0) {
            return "${req.lat}-${req.lng}-${req.locationBoxArea}"
        }
        return "${req.query.lowercase(Locale.getDefault())}_${req.useWideSearch}"
    }

    private fun handleStopSearch(req: Ng.StopSearchRequest) : Ng.StopSearchResponse {
        val searchKey = stopSearchAsCacheKey(req)
        // Check cache first...
        val cachedResult =  positionSearchCache.getIfPresent(searchKey)
        if (cachedResult != null) {
            reportStat("stop_search_cache_hit")
            return cachedResult
        }

        val response = Ng.StopSearchResponse.newBuilder()

        if (req.query.isNotEmpty()) {
            val q = URLEncoder.encode(req.query, "UTF-8")
            val url = if (req.maxResults <= 0) stopSearchUrl(q) else stopSearchUrl(q, req.maxResults)
            val data = fromJsonToResRobotStopData(httpLoader(url))
            val allStops = data.stopLocationOrCoordLocation.toMutableSet()

            if (req.useWideSearch) {
                val wq = URLEncoder.encode("(${req.query}", "UTF-8")
                val wideUrl = if (req.maxResults <= 0) stopSearchUrl(wq) else stopSearchUrl(wq, req.maxResults)
                allStops.addAll(fromJsonToResRobotStopData(httpLoader(wideUrl)).stopLocationOrCoordLocation)
            }

            for (stop in allStops) {
                if (stop.StopLocation == null) {
                    continue
                }

                val newStop = createStopPositionFromResRobotData(stop.StopLocation)
                val existingStop = ensureStopExists(newStop)

                check(existingStop.persisted) { "Should get a persisted stop.." }

                if (existingStop.maybeUpdateWithInfoFrom(newStop)) {
                    withConnection { existingStop.updateToDb(it) }
                }
                // Don't add meta stops, they kind of don't work.
                // https://support.trafiklab.se/org/trafiklabse/d/saknar-realtidsdata-i-resrobot-for-malartag/?subscription=mfk187uw54k9ji1o8nkqaaoznxza1dnk#c4548684
                if (configProvider.readIntValueOrDefault("drop_meta_stops_in_search", 1) > 0) {
                    if (newStop.isMetaStop()) {
                        continue
                    }
                }
                response.addStopData(existingStop.toStopData())
            }
        }

        if (req.lat != 0.0) {
            val box = req.locationBoxArea
            val locationResults = withConnection {
                queryByLocationBox(it,
                    req.lng - box, req.lng + box,
                    req.lat - box, req.lat + box)
            }
            for (stop in locationResults) {
                response.addStopData(stop.toStopData())
            }
        }

        val builtResult = response.build()
        positionSearchCache.put(searchKey, builtResult)
        if (builtResult.stopDataList.isEmpty()) {
            reportStat("empty_stop_search_result")
        }
        return builtResult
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

    fun getStopPositionFromCacheOrDb(sid : String) : StopPosition? {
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

        operatorConfigCache.refreshConfig(operatorConfig, newConfig.build())
    }

    private fun isLegacyRequest(request: StopDataRequest) : Boolean {
        return request.site.strSiteId.isEmpty() && request.siteId != 0L
    }

    private fun handleStopLoadData(request : Ng.StopDataRequest, response : ResponseData.Builder,
                                   incrementPopuplarity : Boolean= true) {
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

        // Increment stop popularity.
        if (incrementPopuplarity) {
            val existing = stopPopularity.getIfPresent(site.strSiteId)
            stopPopularity.put(site.strSiteId, if (existing == null) 1 else existing + 1)
            // Maybe start auto fetching this stop.
            maybeStartPeriodicFetching()
        }

        val filterPredicate = FilterPredicate(request)
        val cacheExpiredPredicate = if (filterPredicate.isInitialized())
            CacheExpiredPredicate(configProvider, clock, filterPredicate) else null
        val departuresCacheResult = departureCache.get(site, cacheExpiredPredicate)
        if (!request.departuresFilter.equals(AUTO_FETCHER_FILTER)) {
            reportStat(departuresCacheResult.cacheHit.toString(), "UserCacheHit")
        }
        val departures = departuresCacheResult.data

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
            departures.departures.filter { filterPredicate.test(it) },
            site
        ))
    }

    private fun addAllDeparturesResponse(site: SiteId, departures : DepartureData, response : ResponseData.Builder) {
        val stopData =  getStopPositionFromCacheOrDb(site.strSiteId)
        val allDep = response.allDeparturesResponseBuilder
        val addedSet = mutableSetOf<String>()
        val addedOperatorsSet = mutableSetOf<Ng.ResRobotOperatorEnum>()
        val departureList = mutableListOf<Ng.DepartureData>()

        for (dep in departures.departures) {
            val data = dep.toDepartureData(operatorConfigCache, configProvider)
            departureList.add(data)


            val metaData = dep.findMetaDataConfig(operatorConfigCache)
            if (metaData != null) {
                if (dep.isRealtime() && !metaData.trafficMetaData.hasRealtimeData) {
                    val operator = operatorConfigCache.apply(dep.operatorEnum)
                    val newConfig = operator.data.toBuilder().putDepartureMetadata(
                        metaData.key,
                        TrafficMetaData.newBuilder(metaData.trafficMetaData)
                            .setHasRealtimeData(dep.isRealtime()).build()
                    )
                    operatorConfigCache.refreshConfig(operator, newConfig.build())
                }
            }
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
            val operator = operatorConfigCache.apply(dep.operator)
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
            allDep.addDepartureData(dep)
            addedSet.add(name)
        }
    }

    fun legacyHintResponse() : WidgetLoadResponseData {
        return WidgetLoadResponseData.newBuilder()
            .setLine1("Äldre konfig - fixa mig!")
            .setLine2("Du kan behöva konfigurera om denna hållplats för att den ska fungera korrekt!")
            .build()
    }

    private fun createWidgetLoadResponse(request: StopDataRequest, inputData : List<SingleDepartureData>,
     resolvedSite : Ng.SiteId) : WidgetLoadResponseData {
        val maxItemInResponse = configProvider.readIntValueOrDefault("items_to_render_in_response", 4)
        val cutoffMinutes = configProvider.readIntValueOrDefault("minutes_too_far", 80)

        val data = inputData.sortedBy { secondsUntilDeparture(clock, it) }
        val builder = WidgetLoadResponseData.newBuilder()

        // Echo back real site.
        builder.setSite(resolvedSite)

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
            if (data.size == 1 && isLegacyRequest(request)) {
                builder.setLine2("Saknas något? Äldre konfig - konfigurera om mig!")
            }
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
                operatorConfigCache.refreshConfig(config, newConfig)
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