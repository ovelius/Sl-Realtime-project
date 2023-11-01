package se.locutus


import MainComponent
import MainHandler
import com.google.protobuf.kotlin.toByteStringUtf8
import com.google.protobuf.util.JsonFormat
import db.DepartureMetaData
import db.StopPosition
import departures.DepartureData
import jakarta.servlet.ServletException
import jakarta.servlet.annotation.WebServlet
import jakarta.servlet.http.HttpServlet
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import se.locutus.proto.Ng


@WebServlet(urlPatterns = arrayOf("/"))
class MainServlet : HttpServlet() {

    private val handler :MainHandler

    init {
        val p : MainComponent = DaggerMainComponent.create()
        handler = p.getMainHandler()

        val connection = p.getConnection()
        connection.createStatement().executeUpdate(StopPosition.CREATE_TABLE)
        connection.createStatement().executeUpdate(StopPosition.CREATE_INDEX)
        connection.createStatement().executeUpdate(StopPosition.CREATE_DEPATURE_TABLE)
        connection.createStatement().executeUpdate(DepartureMetaData.CREATE_DEPATURE_META_TABLE)
    }

    @kotlin.Throws(ServletException::class, java.io.IOException::class)
    protected override fun doGet(request: HttpServletRequest?, response: HttpServletResponse) {

        val res = handler.handleRequest(Ng.RequestData.getDefaultInstance())

        if (request?.getParameter("reload_config") != null) {
            handler.configProvider.reload()
            response.getWriter().append("Config data was reloaded!")
        } else {
            response.getWriter().append("Hello! Is Gradle working for you? ${res}\n")
        }
    }

    fun binaryContentType(request: HttpServletRequest) : Boolean {
        return request.getHeader("Content-Type").equals("application/octet-stream")
    }

    fun parseRequest(request: HttpServletRequest) : Ng.RequestData {
        if (binaryContentType(request)) {
            reportStat("binary_request_input")
            val bytes = request.inputStream.readBytes()
            return Ng.RequestData.parseFrom(bytes)
        }
        val inputAsString = checkNotNull(request!!.parameterMap["protoJson"]) {
            "missing parameter 'protoJson'"
        }[0]
        val req = Ng.RequestData.newBuilder()
        JsonFormat.parser().merge(inputAsString, req)
        reportStat("json_request_input")
        return req.build()
    }

    @kotlin.Throws(ServletException::class, java.io.IOException::class)
    protected override fun doPost(request: HttpServletRequest?, response: HttpServletResponse) {
        try {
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
}