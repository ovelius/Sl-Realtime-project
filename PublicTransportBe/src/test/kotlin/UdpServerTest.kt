import com.google.protobuf.ByteString
import net.UDP_SERVER_PORT
import net.UdpServer
import org.assertj.core.api.Assertions.assertThat
import se.locutus.getAllStats
import se.locutus.proto.Ng
import se.locutus.proto.Ng.RequestData
import se.locutus.proto.Ng.RequestHeader
import se.locutus.proto.Ng.ResponseHeader
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.util.concurrent.Executors
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

class UdpServerTest {
    val config = ConfigProvider()
    val executor = Executors.newSingleThreadScheduledExecutor()
    var server : UdpServer? = null
    var capturedRequest : RequestData? = null
    val testSocket = DatagramSocket()

    @BeforeTest
    fun setupServer() {
        testSocket.soTimeout = 2000
        server = UdpServer(executor, config) {
            capturedRequest = it

            Ng.ResponseData.newBuilder()
                .setResponseHeader(ResponseHeader.newBuilder().setId(it.requestHeader.id))
                .setPingResponse(Ng.PingRequestResponse.newBuilder().setLocalTimestampMillis(it.pingRequest.localTimestampMillis))
                .build()
        }
        server!!.start()
    }

    @AfterTest
    fun stopServer() {
        server!!.stop()
        executor.shutdown()
        testSocket.close()
    }

    @Test
    fun testPing() {
        val request = RequestData.newBuilder()
            .setRequestHeader(RequestHeader.newBuilder().setId(11).setApi(77))
            .setPingRequest(Ng.PingRequestResponse.newBuilder()
            .setLocalTimestampMillis(99999L))
            .build()
        val bytes = request.toByteArray()
        val packet = DatagramPacket(bytes, bytes.size, InetAddress.getLocalHost(), UDP_SERVER_PORT)

        testSocket.send(packet)

        val responseBytes = ByteArray(1400)
        val responsePacket = DatagramPacket(responseBytes, responseBytes.size)
        testSocket.receive(responsePacket)

        val responseProto = Ng.ResponseData.parseFrom(ByteString.copyFrom(responseBytes, 0, responsePacket.length))


        assertThat(capturedRequest).isEqualTo(request)
        assertThat(responseProto).isEqualTo(Ng.ResponseData.newBuilder()
            .setPingResponse(Ng.PingRequestResponse.newBuilder().setLocalTimestampMillis(99999L))
            .setResponseHeader(ResponseHeader.newBuilder().setId(11))
            .build())
    }
}