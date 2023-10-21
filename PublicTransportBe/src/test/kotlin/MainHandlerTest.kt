import dagger.Component
import db.DatabaseComponent
import db.StopPosition
import departures.stopSearchUrl
import org.assertj.core.api.Assertions
import org.assertj.core.api.Assertions.assertThat
import se.locutus.proto.Ng.PingRequestResponse
import se.locutus.proto.Ng.RequestData
import se.locutus.proto.Ng.RequestHeader
import se.locutus.proto.Ng.ResponseData
import se.locutus.proto.Ng.ResponseHeader
import se.locutus.proto.Ng.StopSearchRequest
import java.sql.Connection
import javax.inject.Inject
import javax.inject.Provider
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

class MainHandlerTest {
    lateinit var mainHandler: MainHandler
    lateinit var fakeLoader : TestDbModule.FakeHttpLoader
    lateinit var testDb : TestDbModule.TestDbCreator
    lateinit var connection : Connection

    @Component(modules = [MainModule::class, TestDbModule::class])
    interface TestComponentMain : MainComponent {
        fun inject(test : MainHandlerTest)

        fun testDb() : TestDbModule.TestDbCreator

        fun loader():  TestDbModule.FakeHttpLoader
    }

    @BeforeTest
    fun createMain() {
        val componentMain = DaggerMainHandlerTest_TestComponentMain.create()
        componentMain.inject(this)

        connection = componentMain.getConnection()
        mainHandler = componentMain.getMainHandler()
        fakeLoader = componentMain.loader()
        testDb = componentMain.testDb()
        testDb.createTables()
    }

    @AfterTest
    fun after() {
        testDb.dropTables()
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

        val data = DepartureDataTest::class.java.getResource("stop_search.json")!!.readText(Charsets.UTF_8)
        fakeLoader.putFakeResponse(stopSearchUrl("test").toString(), data)

        val res = mainHandler.handleRequest(req)

        assertThat(res.stopSearchResponse.stopDataCount).isEqualTo(10)

        for (stop in res.stopSearchResponse.stopDataList) {
            val loadStop = StopPosition(stop.site.strSiteId, connection)
            assertThat(loadStop.persisted).`as`("Stop got persisted").isTrue()
        }
    }
}