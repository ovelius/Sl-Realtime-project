package se.locutus


import MainComponent
import MainHandler
import com.google.common.collect.ImmutableMap
import com.google.protobuf.util.JsonFormat
import db.OperatorConfigDb
import db.StopPosition
import db.queryByDepartureName
import departures.departureBoardFUrlFor
import jakarta.servlet.ServletException
import jakarta.servlet.annotation.WebServlet
import jakarta.servlet.http.HttpServlet
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import net.UdpServer
import readConfigFileData
import se.locutus.proto.Ng
import java.time.Clock
import java.util.*
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.function.Predicate


const val MENU_PATH = "/menu"
const val STOPS_PATH = "/stops"
const val DEPARTURE_PATH = "/departure"
const val STATS_PATH = "/stats"
const val CONFIG_PATH = "/config"
const val LEGACY_PATH = "/NG"

@WebServlet(urlPatterns = ["/", LEGACY_PATH, MENU_PATH, STOPS_PATH, CONFIG_PATH, STATS_PATH, DEPARTURE_PATH])
class MainServlet : HttpServlet() {

    private val mainComponent : MainComponent = DaggerMainComponent.create()
    private val handler :MainHandler = mainComponent.getMainHandler()
    private val workerPool: ExecutorService =
        Executors.newFixedThreadPool(handler.configProvider.readIntValueOrDefault("thread_pool_size", 10))
    private val udpServer: UdpServer = UdpServer(workerPool, handler.configProvider, handler)

    init {
        mainComponent.getConnectionProvider().get().use {
            it.createStatement().executeUpdate(StopPosition.CREATE_TABLE)
            it.createStatement().executeUpdate(StopPosition.CREATE_DEPATURE_TABLE)
            it.createStatement().executeUpdate(OperatorConfigDb.CREATE_OPERATOR_CONFIG_TABLE)
            try {
                it.createStatement().executeUpdate(StopPosition.TRY_CREATE_INDEX)
            } catch (e: Exception) {
                System.err.println("Failed to create index $e")
                e.printStackTrace()
            }
        }
        udpServer.start()
        reportStat("Main servlet startup at ${Date()}")
    }

    private fun doHomeGet(request: HttpServletRequest?, response: HttpServletResponse) {
        request!!.setAttribute("poolStats", mainComponent.getPoolStats())
        request.setAttribute("requestFailureRatio", sampleRequestFailureRate())
        request.setAttribute("requestWindowSize", requestWindowSize())
        request.getRequestDispatcher("./menu.jsp").forward(request, response)
    }

    private fun doStatsGet(request: HttpServletRequest?, response: HttpServletResponse) {
        val popularMap = handler.stopPopularity.asMap()
        val popularStops = ImmutableMap.Builder<StopPosition, Int>()
        for (popular in popularMap) {
            handler.getStopPositionFromCacheOrDb(popular.key)?.let { popularStops.put(it, popular.value) }
        }
        val hourSamples = handler.hourlyStatsCollector.getHourlySamples()
        val backendHourSamples = handler.backendStatsCollector.getHourlySamples()
        request!!.setAttribute("popularStops", popularStops.build())
        request!!.setAttribute("clientApiVersions", clientVersionMap)
        request!!.setAttribute("hourSamples", hourSamples)
        request!!.setAttribute("backendHourSamples", backendHourSamples)
        request.getRequestDispatcher("./stats.jsp").forward(request, response)
    }

    private fun doConfigGet(request: HttpServletRequest?, response: HttpServletResponse) {
        request!!.setAttribute("configData", readConfigFileData())
        request.getRequestDispatcher("./config.jsp").forward(request, response)
    }

    private fun doDepartureGet(request: HttpServletRequest?, response: HttpServletResponse) {
        val dep = request!!.getParameter("departure")
        mainComponent.getConnectionProvider().get().use {
            val stops = queryByDepartureName(it, dep)
            request.setAttribute("stops", stops)
        }
        request.setAttribute("departure", dep)
        request.getRequestDispatcher("./departure.jsp").forward(request, response)
    }

    private fun doStopsGet(request: HttpServletRequest?, response: HttpServletResponse) {
        if (request!!.getParameter("stopSearch") != null) {
            val q = request.getParameter("stopSearch")

            val searchReq = Ng.RequestData.newBuilder()
                .setStopSearchRequest(Ng.StopSearchRequest.newBuilder().setQuery(q).setUseWideSearch(true))
                .build()
            val stopSearchResponse = handler.handleRequest(searchReq).stopSearchResponse

            request.setAttribute("stopSearchResponse", stopSearchResponse)
            request.getRequestDispatcher("./stops.jsp").forward(request, response)
        }
        if (request.getParameter("stopId") != null) {
            val stopId = request.getParameter("stopId")

            val siteId = Ng.SiteId.newBuilder().setStrSiteId(stopId).build()
            val req = Ng.RequestData.newBuilder()
                .setStopDataRequest(Ng.StopDataRequest.newBuilder().setSite(siteId))
                .build()

            val allDepartures = handler.handleRequest(req).allDeparturesResponse
            val allRealtimeData = handler.departureCache.get(siteId) { false }

            val url = departureBoardFUrlFor(siteId.strSiteId, 60)
            val rawData = mainComponent.getHttpLoader()(url)

            mainComponent.getConnectionProvider().get().use {
                val stop = StopPosition(stopId, it)
                request.setAttribute("stop", stop)
                request.setAttribute("allDepartures", allDepartures)
                request.setAttribute("allRealtimeData", allRealtimeData)
                request.setAttribute("rawData", rawData)
                request.setAttribute("clock", Clock.systemUTC())
            }
            request.getRequestDispatcher("./stop.jsp").forward(request, response)
        }
    }


    @kotlin.Throws(ServletException::class, java.io.IOException::class)
    protected override fun doGet(request: HttpServletRequest?, response: HttpServletResponse) {
        if (request?.getParameter("reload_config") != null) {
            handler.configProvider.reload()
            response.getWriter().append("Config data was reloaded!")
        } else {
            when (request!!.servletPath) {
                MENU_PATH -> {
                    doHomeGet(request, response)
                }
                STOPS_PATH -> {
                    doStopsGet(request, response)
                }
                DEPARTURE_PATH -> {
                    doDepartureGet(request, response)
                }
                STATS_PATH -> {
                    doStatsGet(request, response)
                }
                CONFIG_PATH -> {
                    doConfigGet(request, response)
                }
                else -> {
                    response.sendRedirect(MENU_PATH)
                }
            }
        }
    }


    private fun binaryContentType(request: HttpServletRequest) : Boolean {
        return Objects.equals(request.getHeader("Content-Type"), "application/octet-stream")
    }

    private fun parseRequest(request: HttpServletRequest) : Ng.RequestData {
        if (binaryContentType(request)) {
            reportStat("binary_request_input")
            val bytes = request.inputStream.readBytes()
            return Ng.RequestData.parseFrom(bytes)
        }
        val inputAsString = checkNotNull(request.parameterMap["protoJson"]) {
            "missing parameter 'protoJson'"
        }[0]
        val req = Ng.RequestData.newBuilder()
        JsonFormat.parser().merge(inputAsString, req)
        reportStat("json_request_input")
        return req.build()
    }

    @kotlin.Throws(ServletException::class, java.io.IOException::class)
    protected override fun doPost(request: HttpServletRequest?, response: HttpServletResponse) {
        if (CONFIG_PATH == request!!.servletPath) {
            val json = request!!.getParameter("config")
            handler.configProvider.storeNew(json)
            request!!.setAttribute("configData", readConfigFileData())
            request.getRequestDispatcher("./config.jsp").forward(request, response)
            return
        }
        try {
            reportStat("http_request")
            val protoRequest = parseRequest(request!!)
            val protoResponse = handler.handleRequest(protoRequest)

            if (binaryContentType(request)) {
                response.setHeader("Content-Type", "application/octet-stream")
                protoResponse.writeTo(response.outputStream)
            } else {
                val outputAsString = JsonFormat.printer().print(protoResponse)
                response.writer.append(outputAsString)
            }
        } catch (e : Exception) {
            reportException(e)
            e.printStackTrace(response.writer)
        }
    }

    companion object {
        private const val serialVersionUID = 1L
    }

    override fun destroy() {
        super.destroy()
        udpServer.stop()
        workerPool.shutdown()
    }
}