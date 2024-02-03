package net

import main.ConfigProvider
import RequestHandlerFunction
import com.google.protobuf.ByteString
import se.locutus.proto.Ng
import se.locutus.reportException
import se.locutus.reportStat
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.util.concurrent.Executor
import java.util.concurrent.atomic.AtomicInteger

const val UDP_SERVER_PORT = 1701
const val BUFFER_SIZE = 1400
const val STAT_RESOLUTION = 10

class UdpServer (
    val executor : Executor,
    val configProvider: ConfigProvider,
    val handler : RequestHandlerFunction) {

    var socket : DatagramSocket? = null
    var running  = false

    private var rxBytes = AtomicInteger(-1)
    private var txBytes = AtomicInteger(-1)
    private var tx = AtomicInteger(-1)
    private var rx = AtomicInteger(-1)

    fun start() {
        check(socket == null) { "Socket already created" }
        reportStat("udp_socket_started")
        socket = DatagramSocket(UDP_SERVER_PORT)


        running = true

        val workerCount = configProvider.readIntValueOrDefault("udp_tasks", 10)
        for (i in 0.. workerCount) {
            reportStat("udp_task_worker_created")
            executor.execute(requestResponse)
        }
    }

    fun stop() {
        check( socket != null) {"Must have socket!"}
        running = false
        socket!!.close()
    }

    val requestResponse = {
        while (running) {
            try {
                val packet = readPacket()
                val request = Ng.RequestData.parseFrom(ByteString.copyFrom(packet.data, 0, packet.length))
                reportStat("udp_request")
                val response = handler.invoke(request)
                sendResponse(packet, response)
            } catch (e: Exception) {
                e.printStackTrace()
                reportException(e)
            }
        }
    }

    private fun readPacket(): DatagramPacket {
        val packetBuffer = ByteArray(BUFFER_SIZE)
        val packet = DatagramPacket(packetBuffer, packetBuffer.size)
        socket!!.receive(packet)
        rxBytes.addAndGet(packet.length)

        if (rx.incrementAndGet() % STAT_RESOLUTION == 0) {
            reportStat("rx", rx.getAndSet(0))
            reportStat("rxBytes", rxBytes.getAndSet(0))
        }
        return packet
    }

    private fun sendResponse(
        source: DatagramPacket,
        response: Ng.ResponseData
    ) {
        val data = response.toByteArray()
        socket!!.send(
            DatagramPacket(
                data, data.size,
                source.address,
                source.port
            )
        )
        txBytes.addAndGet(data.size)

        if (tx.incrementAndGet() % STAT_RESOLUTION == 0) {
            reportStat("tx", tx.getAndSet(0))
            reportStat("txBytes", txBytes.getAndSet(0))
        }
    }
}