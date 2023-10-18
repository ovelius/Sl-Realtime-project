import dagger.Component
import db.DatabaseComponent
import org.assertj.core.api.Assertions
import org.assertj.core.api.Assertions.assertThat
import se.locutus.proto.Ng.PingRequestResponse
import se.locutus.proto.Ng.RequestData
import se.locutus.proto.Ng.RequestHeader
import se.locutus.proto.Ng.ResponseData
import se.locutus.proto.Ng.ResponseHeader
import kotlin.test.BeforeTest
import kotlin.test.Test

class MainHandlerTest {
    lateinit var mainHandler: MainHandler
    @Component(modules = [MainModule::class, TestDbModule::class])
    interface TestComponentMain : MainComponent {
    }

    @BeforeTest
    fun createMain() {
        mainHandler = DaggerMainHandlerTest_TestComponentMain.create().getMainHandler()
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
}