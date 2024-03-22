import com.google.common.base.Utf8
import dagger.Component
import db.OperatorConfigDb
import db.StopPosition
import departures.*
import org.assertj.core.api.Assertions.`as`
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.data.Percentage
import se.locutus.getAllExceptions
import se.locutus.getAllStats
import se.locutus.proto.*
import se.locutus.proto.Ng.LineFilter
import se.locutus.proto.Ng.OperatorConfig
import se.locutus.proto.Ng.PingRequestResponse
import se.locutus.proto.Ng.RequestData
import se.locutus.proto.Ng.RequestHeader
import se.locutus.proto.Ng.ResponseData
import se.locutus.proto.Ng.ResponseHeader
import se.locutus.proto.Ng.SetDepartureMetaData
import se.locutus.proto.Ng.SiteId
import se.locutus.proto.Ng.StopDataRequest
import se.locutus.proto.Ng.StopSearchRequest
import se.locutus.proto.Ng.TrafficMetaData
import se.locutus.proto.Ng.WidgetLoadResponseData
import se.locutus.resetAll
import java.net.URLEncoder
import java.sql.Connection
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.fail

class MainHandlerTest {
    @Inject
    lateinit var mainHandler: MainHandler
    @Inject
    lateinit var fakeLoader : TestDbModule.FakeHttpLoader
    @Inject
    lateinit var testDb : TestDbModule.TestDbCreator
    @Inject
    lateinit var connection : Connection
    @Inject
    lateinit var fakeClock: TestDbModule.FakeClock

    @Singleton
    @Component(modules = [MainModule::class, TestDbModule::class, DeparturesModule::class])
    interface TestComponentMain : MainComponent {
        fun inject(test : MainHandlerTest)
        fun testDb() : TestDbModule.TestDbCreator
    }

    @BeforeTest
    fun createMain() {
        resetAll()
        val componentMain = DaggerMainHandlerTest_TestComponentMain.create()
        componentMain.inject(this)
        testDb = componentMain.testDb()
        testDb.createTables()
    }

    @AfterTest
    fun after() {
        testDb.dropTables()
        fakeLoader.reset()
    }

    @Test
    fun testPing() {
        val req = RequestData.newBuilder()
            .setRequestHeader(RequestHeader.newBuilder().setId(111))
            .setPingRequest(PingRequestResponse.newBuilder().setLocalTimestampMillis(123))
            .build()

        val res = mainHandler.handleRequest(req)
        val wantResponse = ResponseData.newBuilder()
            .setResponseHeader(ResponseHeader.newBuilder().setId(111))
            .setPingResponse(PingRequestResponse.newBuilder().setLocalTimestampMillis(123))
            .build()

        assertThat(res).isEqualTo(wantResponse)
    }

    @Test
    fun testStopSearch() {
        val req = prepareStopSearch("test& ")
        val url = stopSearchUrl(URLEncoder.encode("test& ", "UTF-8")).toString()

        val res = handelRequestNoError(req)

        assertThat(fakeLoader.requests).isEqualTo(mapOf(url to 1))
        assertThat(res.stopSearchResponse.stopDataCount).isEqualTo(8)
        assertThat(res.stopSearchResponse.stopDataList[0].trafficTypeCount).isEqualTo(5)

        for (stop in res.stopSearchResponse.stopDataList) {
            val loadStop = StopPosition(stop.site.strSiteId, connection)
            assertThat(loadStop.persisted).`as`("Stop got persisted").isTrue()
        }
        assertThat(mainHandler.positionCache.size()).isEqualTo(10)
    }

    @Test
    fun testStopSearchIsCached() {
        val req = prepareStopSearch("test& ")
        val url = stopSearchUrl(URLEncoder.encode("test& ", "UTF-8")).toString()

        val res = handelRequestNoError(req)
        assertThat(res.stopSearchResponse.stopDataCount).isEqualTo(8)
        val res2 = mainHandler.handleRequest(req)
        assertThat(res2.stopSearchResponse.stopDataCount).isEqualTo(8)

        // Only one request.
        assertThat(fakeLoader.requests).isEqualTo(mapOf(url to 1))
    }

    @Test
    fun testStopSearchByLocation() {
        handelRequestNoError(prepareStopSearch("test& "))

        val l = 57.732456
        val ln = 12.023477
        val positionRequest = requestData {
            stopSearchRequest = stopSearchRequest{
                lat = l
                lng = ln
                locationBoxArea = 0.008
            }
        }

        val res = handelRequestNoError(positionRequest)


        assertThat(res.stopSearchResponse.stopDataCount).isEqualTo(2)
        val stop1 = res.stopSearchResponse.stopDataList[0]
        val stop2 = res.stopSearchResponse.stopDataList[1]
        assertThat(stop1.canonicalName).isEqualTo("Göteborg Sävenäs lokstation")
        assertThat(stop2.canonicalName).isEqualTo("Göteborg Bellevue")

        val dist1 = calculateDistanceInMeters(l, ln, stop1.lat, stop1.lng)
        val dist2 = calculateDistanceInMeters(l, ln, stop2.lat, stop2.lng)

        assertThat(dist1).isCloseTo( 732.642, Percentage.withPercentage(0.01))
        assertThat(dist2).isEqualTo(0.0)
    }

    @Test
    fun testWideStopSearch() {
        val req = prepareStopSearch("test& ", true, 2)

        val res = handelRequestNoError(req)

        // Still only 10 results, got de-duped!
        assertThat(res.stopSearchResponse.stopDataCount).isEqualTo(8)
    }

    @Test
    fun testGetDepartures() {
        val url = departureBoardFUrlFor("1234", DURATION_NO_FILTER).toString()
        val data = setLoadFileAndSetClockFromIt("kista.json", fakeClock)
        fakeLoader.putFakeResponse(url, data)

        fakeLoader.putFakeResponse("https://afde-slweb-prod-axgjc2gedaepaveg.z01.azurefd.net/frontend/2.8/favicon-32x32.png",
            "img".toByteArray())
        fakeLoader.putFakeResponse("https://www.vy.se/images/favicon.png",
            "img".toByteArray())

        val stop = StopPosition(
            "1234", "SuperStop", 1.0, 2.0
        )
        stop.persistToDb(connection)
        assertThat(stop.maybeUpdateDepartures(connection, listOf(newDeparture("999 Kista")
            // A different operator!
            .setOperator(Ng.ResRobotOperatorEnum.VY_NATTAG)
            .build())))
            .isEqualTo(1)
        assertThat(stop.getAllDepartures(connection)).hasSize(1)

        val req = RequestData.newBuilder()
            .setStopDataRequest(StopDataRequest.newBuilder().setSite(SiteId.newBuilder().setStrSiteId("1234")))
            .build()

        val res = handelRequestNoError(req)

        val expectedSize = 11
        assertThat(res.allDeparturesResponse.departureDataCount).isEqualTo(expectedSize)
        // Was sorted last =)
        assertThat(res.allDeparturesResponse.departureDataList[expectedSize - 1].canonicalName).isEqualTo("999 Kista")
        assertThat(res.allDeparturesResponse.stopData.canonicalName).isEqualTo("SuperStop")
        assertThat(res.operatorConfigCount).isEqualTo(2)


        val slOperator = res.operatorConfigList.find { it.operator == Ng.ResRobotOperatorEnum.SL }
        assertThat(slOperator?.faviconUrl).isNotEmpty()
        assertThat(slOperator?.faviconBytesPng).isNotEmpty()

        // New departures was put in!
        assertThat(stop.getAllDepartures(connection)).hasSize(11)

        // Popularity incremented.
        assertThat(mainHandler.stopPopularity.asMap()).isEqualTo(mapOf("1234" to 1))
    }

    @Test
    fun testGetDeparturesLegacy() {
        val url = departureBoardFUrlFor("740012883", DURATION_DEFAULT).toString()
        val data = setLoadFileAndSetClockFromIt("kista.json", fakeClock)
        fakeLoader.putFakeResponse(url, data)

        val stop = StopPosition(
            "1234", "SuperStop", 1.0, 2.0
        )
        stop.persistToDb(connection)

        val req = RequestData.newBuilder()
            .setStopDataRequest(
                StopDataRequest.newBuilder()
                     .addLineFilter(LineFilter.newBuilder().setGroupOfLineId(-477668346).setDirectionId(1))
                    .setSiteId(9302))
            .build()


        val res = handelRequestNoError(req)

        var expectedLoadResponse = WidgetLoadResponseData.newBuilder()
            .setLine1("11 Akalla")
            .setLine2("11 Akalla 29 min,  11 Akalla 44 min.,  11 Akalla 59 min.")
            .setMinutes("14 min")
            .setSeconds(840)
            .setSite(SiteId.newBuilder().setStrSiteId("740012883"))
            .setTrafficType(Ng.NgTrafficType.METRO)
            .build()

        assertThat(res.loadResponse).isEqualTo(expectedLoadResponse)
    }

    @Test
    fun testGetWidgetResponseData() {
        val url = departureBoardFUrlFor("123", DURATION_DEFAULT).toString()
        val data = setLoadFileAndSetClockFromIt("fridhemsplan.json", fakeClock)
        fakeLoader.putFakeResponse(url, data)

        val req = RequestData.newBuilder()
            .setStopDataRequest(StopDataRequest.newBuilder()
                .setDeparturesFilter(Ng.DeparturesFilter.newBuilder()
                    .addDepartures("61 Moa Martinsons torg")
                    .addDepartures("Arlanda terminal 2-3 buss"))
                .setSite(SiteId.newBuilder().setStrSiteId("123")))
            .build()

        val res = mainHandler.handleRequest(req)

        var expectedLoadResponse = WidgetLoadResponseData.newBuilder()
            .setLine1("61 Moa Martinsons torg")
            .setLine2("Arlanda terminal 2-3 buss 18 min.,  61 Moa Martinsons torg 33 min.,  Arlanda terminal 2-3 buss 38 min.,  61 Moa Martinsons torg 53 min.")
            .setMinutes("13 min")
            .setSeconds(780)
            .setSite(SiteId.newBuilder().setStrSiteId("123"))
            .setTrafficType(Ng.NgTrafficType.BUS)
            .build()

        assertThat(res.loadResponse).isEqualTo(expectedLoadResponse)

        fakeLoader.putFakeResponse(url, data)
        val req2 = RequestData.newBuilder()
            .setStopDataRequest(StopDataRequest.newBuilder()
                .setDeparturesFilter(Ng.DeparturesFilter.newBuilder()
                    .addDepartures("61 Moa Martinsons torg"))
                .addLineFilter(Ng.LineFilter.newBuilder()
                    .setGroupOfLineId("19".hashCode())
                    .setDirectionId(2))
                .addLineFilter(Ng.LineFilter.newBuilder()
                    .setGroupOfLineId("19".hashCode())
                    .setDirectionId(1))
                .setSite(SiteId.newBuilder().setStrSiteId("123")))
            .build()

        val res2 = mainHandler.handleRequest(req2)

        expectedLoadResponse = WidgetLoadResponseData.newBuilder()
            .setLine1("19 Alvik")
            .setMinutes("3 min")
            .setTrafficType(Ng.NgTrafficType.METRO)
            .setSeconds(180)
            .setSite(SiteId.newBuilder().setStrSiteId("123"))
            .setLine2("19 Hagsätra 11 min.,  61 Moa Martinsons torg 13 min,  19 Alvik 13 min,  19 Hagsätra 21 min.")
            .build()

        assertThat(res2.loadResponse).isEqualTo(expectedLoadResponse)


        assertThat(mainHandler.operatorConfigCache.operatorConfigCache.size()).isEqualTo(2)
    }

    @Test
    fun testGetLegacyMetroResponseData() {
        val url = departureBoardFUrlFor("111", DURATION_DEFAULT).toString()
        val data = setLoadFileAndSetClockFromIt("fridhemsplan.json", fakeClock)
        fakeLoader.putFakeResponse(url, data)

        val req = RequestData.newBuilder()
            .setStopDataRequest(
                StopDataRequest.newBuilder()
                    .addLineFilter(LineFilter.newBuilder().setGroupOfLineId(-477668346).setDirectionId(1))
              .setSite(SiteId.newBuilder().setStrSiteId("111")))
            .build()

        val res = mainHandler.handleRequest(req)

        var expectedLoadResponse = WidgetLoadResponseData.newBuilder()
            .setLine1("11 Akalla")
            .setLine2("10 Hjulsta 7 min,  11 Akalla 12 min,  10 Hjulsta 17 min,  11 Akalla 22 min")
            .setMinutes("3 min")
            .setSeconds(180)
            .setSite(SiteId.newBuilder().setStrSiteId("111"))
            .setTrafficType(Ng.NgTrafficType.METRO)
            .build()

        assertThat(res.loadResponse).isEqualTo(expectedLoadResponse)
    }

    @Test
    fun testGetWidgetNoDeparturesResponse() {
        val url = departureBoardFUrlFor("123", DURATION_DEFAULT).toString()
        val data = setLoadFileAndSetClockFromIt("fridhemsplan.json", fakeClock)
        fakeLoader.putFakeResponse(url, data)

        val req = RequestData.newBuilder()
            .setStopDataRequest(StopDataRequest.newBuilder()
                .setDeparturesFilter(Ng.DeparturesFilter.newBuilder()
                    .addDepartures("yheheh garbage"))
                .setSite(SiteId.newBuilder().setStrSiteId("123")))
            .build()

        val res = mainHandler.handleRequest(req)

        var expectedLoadResponse = WidgetLoadResponseData.newBuilder()
            .setSite(SiteId.newBuilder().setStrSiteId("123"))
            .build()

        assertThat(res.loadResponse).isEqualTo(expectedLoadResponse)
    }

    @Test
    fun testUpdateDeparturesFromWidgetLoadResponseAfterStopSearch() {
        val req = RequestData.newBuilder()
            .setStopSearchRequest(StopSearchRequest.newBuilder().setQuery("test& ").setMaxResults(10))
            .build()
        val url = stopSearchUrl(URLEncoder.encode("test& ", "UTF-8"), 10).toString()
        val data = DepartureDataTest::class.java.getResource("stop_search.json")!!.readText(Charsets.UTF_8)
        fakeLoader.putFakeResponse(url, data)

        val res = mainHandler.handleRequest(req)

        val firstStop = res.stopSearchResponse.stopDataList[0]
        val firstSite = firstStop.site

        val url2 = departureBoardFUrlFor(firstSite.strSiteId, DURATION_DEFAULT).toString()
        val data2 = setLoadFileAndSetClockFromIt("fridhemsplan.json", fakeClock)
        fakeLoader.putFakeResponse(url2, data2)

        // Make sure map isn't empty =)
        val stop = mainHandler.positionCache.getIfPresent(firstSite.strSiteId)
        assertThat(stop).isNotNull()
        stop!!.inMemoryDepartures = mutableMapOf("11 Hjulsta" to Ng.DepartureData.getDefaultInstance())

        val req2 = requestData {
            stopDataRequest = stopDataRequest{
                site = firstSite
                departuresFilter = departuresFilter {
                    departures.add("11 Hjulsta")
                    departures.add("11 Akalla")
                }
            }
        }
        mainHandler.handleRequest(req2)

        // It was updated, yay!
        assertThat(stop.getAllDepartures(connection)).hasSize(21)
    }

    @Test
    fun testGetDeparturesWithStringReplacements() {
        val url = departureBoardFUrlFor("1234", DURATION_DEFAULT).toString()
        val data = setLoadFileAndSetClockFromIt("grona.json", fakeClock)
        fakeLoader.putFakeResponse(url, data)

        val firstConfig = OperatorConfigDb(Ng.ResRobotOperatorEnum.SL, connection)
        firstConfig.data = OperatorConfig.newBuilder().setOperator(Ng.ResRobotOperatorEnum.SL)
            .putDepartureMetadata(fallBackMetaDataKey(Ng.NgTrafficType.TRAM), Ng.TrafficMetaData.newBuilder()
                .setRemoveStringInDepartureName("Stockholm").build())
            .build()
        firstConfig.updateOrPersist(connection)

        val req = requestData {
            stopDataRequest = stopDataRequest{
                site = siteId{
                    strSiteId = "1234"
                }
                departuresFilter = departuresFilter {
                    departures.add("7 Waldemarsudde")
                }
            }
        }
        val res = mainHandler.handleRequest(req)

        val loadResponse = widgetLoadResponseData {
            line1 = "7 Waldemarsudde"
            line2 = "7 Waldemarsudde 10 min.,  7 Waldemarsudde 20 min.,  7 Waldemarsudde 30 min.,  7 Waldemarsudde 40 min."
            minutes = "Nu"
            trafficType = Ng.NgTrafficType.TRAM
            site = siteId{
                strSiteId = "1234"
            }
        }

        val wantResponse = ResponseData.newBuilder()
            .setLoadResponse(loadResponse)
            .setResponseHeader(ResponseHeader.newBuilder())
            .build()

        assertThat(res).isEqualTo(wantResponse)
    }

    @Test
    fun testHandleUpdateMetadata() {
        val firstConfig = OperatorConfigDb(Ng.ResRobotOperatorEnum.BUS4YOU, connection)
        firstConfig.data = OperatorConfig.newBuilder().setOperator(Ng.ResRobotOperatorEnum.BUS4YOU).build()
        firstConfig.updateOrPersist(connection)

        val req = RequestData.newBuilder()
            .setRequestHeader(RequestHeader.newBuilder().setId(111))
            .setSetDepatureMetaData(SetDepartureMetaData.newBuilder()
                .setDepartureData(Ng.DepartureData.newBuilder()
                    .setTrafficType(Ng.NgTrafficType.TRAM)
                    .setOperator(Ng.ResRobotOperatorEnum.BUS4YOU)
                    .setColor(555)))
            .build()

        val res = mainHandler.handleRequest(req)

        val wantResponse = ResponseData.newBuilder()
            .setResponseHeader(ResponseHeader.newBuilder().setId(111))
            .build()

        assertThat(res).isEqualTo(wantResponse)

        val key = fallBackMetaDataKey(Ng.NgTrafficType.TRAM)
        val meta = OperatorConfigDb(Ng.ResRobotOperatorEnum.BUS4YOU, connection)

        assertThat(meta.persisted).isTrue()
        assertThat(meta.data.departureMetadataMap["Main_TRAM"]!!.color).isEqualTo(555)
    }

    @Test
    fun testHandleUpdateMetadataWithRealtime() {
        // Put base config for SL and BUS 179.
        val firstConfig = OperatorConfigDb(Ng.ResRobotOperatorEnum.SL, connection)
        firstConfig.data = OperatorConfig.newBuilder().setOperator(Ng.ResRobotOperatorEnum.SL).build()
        firstConfig.updateOrPersist(connection)
        val config = mainHandler.operatorConfigCache.apply(Ng.ResRobotOperatorEnum.SL)
        config.data = OperatorConfig.newBuilder(config.data)
            .putDepartureMetadata(primaryMetaDataKey(Ng.NgTrafficType.BUS, "179"),
                Ng.TrafficMetaData.newBuilder().setColor(123).build())
            .build()

        mainHandler.operatorConfigCache.refreshConfig(config, config.data)

        // Fetch the data.
        val url = departureBoardFUrlFor("1234", DURATION_NO_FILTER).toString()
        val data = setLoadFileAndSetClockFromIt("kista.json", fakeClock)
        fakeLoader.putFakeResponse(url, data)

        val req = RequestData.newBuilder()
            .setStopDataRequest(StopDataRequest.newBuilder().setSite(SiteId.newBuilder().setStrSiteId("1234")))
            .build()
        val res = handelRequestNoError(req)

        assertThat(res.allDeparturesResponse.departureDataCount).isEqualTo(10)


        val newConfig = mainHandler.operatorConfigCache.apply(Ng.ResRobotOperatorEnum.SL)

        // Realtime flag was set.
        assertThat(newConfig.data.departureMetadataMap).isEqualTo(mapOf("BUS_179" to TrafficMetaData.newBuilder()
            .setColor(123).setHasRealtimeData(true).build()))
    }

    @Test
    fun testGetErrorResponse() {
        val req = RequestData.newBuilder()
            .setRequestHeader(RequestHeader.newBuilder().setId(111))
            .setStopDataRequest(StopDataRequest.getDefaultInstance())
            .build()

        val res = mainHandler.handleRequest(req)

        assertThat(res.errorResponse.message).isNotEmpty()
    }

    @Test
    fun testGetLegacyHintResponse() {
        val req = RequestData.newBuilder()
            .setStopDataRequest(
                StopDataRequest.newBuilder()
                    .addLineFilter(LineFilter.newBuilder().setGroupOfLineId(-477668346).setDirectionId(1))
                    .setSiteId(88888))
            .build()
        val res = mainHandler.handleRequest(req)

        assertThat(res.loadResponse).isEqualTo(mainHandler.legacyHintResponse())
    }

    @Test
    fun testAutoFetcherActivates() {
        mainHandler.configProvider.overrideIntVariableForTest("auto_fetcher_run_seconds", 1)
        // Disable caching.
        mainHandler.configProvider.overrideIntVariableForTest("seconds_always_expired", -999999999)

        val url = departureBoardFUrlFor("123", DURATION_DEFAULT).toString()
        val data = setLoadFileAndSetClockFromIt("fridhemsplan.json", fakeClock)
        fakeLoader.putFakeResponse(url, data)

        val req = RequestData.newBuilder()
            .setStopDataRequest(StopDataRequest.newBuilder()
                .setDeparturesFilter(Ng.DeparturesFilter.newBuilder()
                    .addDepartures("61 Moa Martinsons torg")
                    .addDepartures("Arlanda terminal 2-3 buss"))
                .setSite(SiteId.newBuilder().setStrSiteId("123")))
            .build()

        handelRequestNoError(req)
        // One request, register as popular =)
        assertThat(fakeLoader.requests).isEqualTo(mapOf(url to 1))
        assertThat(mainHandler.stopPopularity.asMap()).isEqualTo(mapOf("123" to 1))

        // Needed again.
        fakeLoader.putFakeResponse(url, data)
        Thread.sleep( 2000 )

        // Data fetched again.
        assertThat(fakeLoader.requests).isEqualTo(mapOf(url to 2))

        // Nothing bad happened!
        assertThat(getAllExceptions()).isEmpty()
        // Dit not become more popular.
        assertThat(mainHandler.stopPopularity.asMap()).isEqualTo(mapOf("123" to 1))
    }

    private fun prepareStopSearch(q : String, wide : Boolean = false, maxNo : Int = 30, file : String = "stop_search.json") : RequestData {
        val req = RequestData.newBuilder()
            .setStopSearchRequest(StopSearchRequest.newBuilder().setQuery(q).setUseWideSearch(wide)
                .setMaxResults(maxNo))
            .build()
        val url = stopSearchUrl(URLEncoder.encode(q, "UTF-8"), maxNo).toString()
        val data = DepartureDataTest::class.java.getResource(file)!!.readText(Charsets.UTF_8)
        fakeLoader.putFakeResponse(url, data)
        if (wide) {
            val url2 = stopSearchUrl(URLEncoder.encode("(${q}", "UTF-8"),maxNo).toString()
            fakeLoader.putFakeResponse(url2, data)
        }
        return req
    }

    private fun handelRequestNoError(req : RequestData) : ResponseData {
        val response = mainHandler.handleRequest(req)
        if (response.hasErrorResponse()) {
            fail("Unexpected Error: ${response.errorResponse}")
        }
        return response
    }
}
