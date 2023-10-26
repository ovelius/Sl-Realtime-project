import dagger.Component
import db.DatabaseComponent
import db.StopPosition
import departures.DeparturesModule
import departures.departureBoardFUrlFor
import departures.stopSearchUrl
import org.assertj.core.api.Assertions
import org.assertj.core.api.Assertions.assertThat
import se.locutus.proto.Ng
import se.locutus.proto.Ng.PingRequestResponse
import se.locutus.proto.Ng.RequestData
import se.locutus.proto.Ng.RequestHeader
import se.locutus.proto.Ng.ResponseData
import se.locutus.proto.Ng.ResponseHeader
import se.locutus.proto.Ng.SiteId
import se.locutus.proto.Ng.StopDataRequest
import se.locutus.proto.Ng.StopSearchRequest
import java.sql.Connection
import javax.inject.Inject
import javax.inject.Provider
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

class MainHandlerTest {
    @Inject
    lateinit var mainHandler: MainHandler
    @Inject
    lateinit var fakeLoader : TestDbModule.FakeHttpLoader
    @Inject
    lateinit var testDb : TestDbModule.TestDbCreator
    @Inject
    lateinit var connection : Connection

    @Component(modules = [MainModule::class, TestDbModule::class, DeparturesModule::class])
    interface TestComponentMain : MainComponent {
        fun inject(test : MainHandlerTest)
        fun testDb() : TestDbModule.TestDbCreator
    }

    @BeforeTest
    fun createMain() {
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
        val req = RequestData.newBuilder()
            .setStopSearchRequest(StopSearchRequest.newBuilder().setQuery("test"))
            .build()

        val url = stopSearchUrl("test").toString()
        val data = DepartureDataTest::class.java.getResource("stop_search.json")!!.readText(Charsets.UTF_8)
        fakeLoader.putFakeResponse(url, data)

        val res = mainHandler.handleRequest(req)

        assertThat(fakeLoader.requests).isEqualTo(mapOf(url to 1))
        assertThat(res.stopSearchResponse.stopDataCount).isEqualTo(10)

        for (stop in res.stopSearchResponse.stopDataList) {
            val loadStop = StopPosition(stop.site.strSiteId, connection)
            assertThat(loadStop.persisted).`as`("Stop got persisted").isTrue()
        }
        assertThat(mainHandler.positionCache.size()).isEqualTo(10)
    }

    @Test
    fun testGetDepartures() {
        val url = departureBoardFUrlFor("123").toString()
        val data = DepartureDataTest::class.java.getResource("kista.json")!!.readText(Charsets.UTF_8)
        fakeLoader.putFakeResponse(url, data)

        val req = RequestData.newBuilder()
            .setStopDataRequest(StopDataRequest.newBuilder().setSite(SiteId.newBuilder().setStrSiteId("123")))
            .build()

        val res = mainHandler.handleRequest(req)


        assertThat(res.allDepaturesResponse.depatureDataCount).isEqualTo(23)
        // TODO: Complete this test!

    }

    @Test
    fun testGetWidgetResponseData() {
        val url = departureBoardFUrlFor("123").toString()
        val data = DepartureDataTest::class.java.getResource("fridhemsplan.json")!!.readText(Charsets.UTF_8)
        fakeLoader.putFakeResponse(url, data)

        val req = RequestData.newBuilder()
            .setStopDataRequest(StopDataRequest.newBuilder()
                .setDeparturesFilter(Ng.DeparturesFilter.newBuilder()
                    .addDepartures("61 Moa Martinsons torg")
                    .addDepartures("Arlanda terminal 2-3 buss"))
                .setSite(SiteId.newBuilder().setStrSiteId("123")))
            .build()

        val res = mainHandler.handleRequest(req)

        assertThat(res.loadResponse.line1).isEqualTo("61 Moa Martinsons torg")
        assertThat(res.loadResponse.line2).isEqualTo("Arlanda terminal 2-3 buss,  61 Moa Martinsons torg,  Arlanda terminal 2-3 buss,  61 Moa Martinsons torg")

        fakeLoader.putFakeResponse(url, data)
        val req2 = RequestData.newBuilder()
            .setStopDataRequest(StopDataRequest.newBuilder()
                .setDeparturesFilter(Ng.DeparturesFilter.newBuilder()
                    .addDepartures("61 Moa Martinsons torg"))
                .addLineFilter(Ng.LineFilter.newBuilder()
                    .setGroupOfLineId("1275001900001".hashCode())
                    .setDirectionId(2))
                .addLineFilter(Ng.LineFilter.newBuilder()
                    .setGroupOfLineId("1275001900001".hashCode())
                    .setDirectionId(1))
                .setSite(SiteId.newBuilder().setStrSiteId("123")))
            .build()

        val res2 = mainHandler.handleRequest(req2)

        assertThat(res2.loadResponse.line1).isEqualTo("19 Alvik T-bana")
        assertThat(res2.loadResponse.line2).isEqualTo("19 Hagsätra T-bana,  61 Moa Martinsons torg,  19 Alvik T-bana,  19 Hagsätra T-bana")

        assertThat(mainHandler.metaDataCache.size()).isEqualTo(4)
    }
}
