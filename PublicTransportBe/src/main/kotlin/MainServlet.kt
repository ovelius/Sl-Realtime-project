package se.locutus


import MainComponent
import MainHandler
import com.google.protobuf.kotlin.toByteStringUtf8
import com.google.protobuf.util.JsonFormat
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
    }

    @kotlin.Throws(ServletException::class, java.io.IOException::class)
    protected override fun doGet(request: HttpServletRequest?, response: HttpServletResponse) {

        val res = handler.handleRequest(Ng.RequestData.getDefaultInstance())

        response.getWriter().append("Hello! Is Gradle working for you? ${res}\n")
    }

    @kotlin.Throws(ServletException::class, java.io.IOException::class)
    protected override fun doPost(request: HttpServletRequest?, response: HttpServletResponse) {
        val inputAsString = request!!.inputStream.bufferedReader().use { it.readText() }
        val req = Ng.RequestData.newBuilder()
        JsonFormat.parser().merge(inputAsString, req)
        val outputAsString = JsonFormat.printer().print(handler.handleRequest(req.build()))
        response.writer.append(outputAsString)
    }

    companion object {
        private const val serialVersionUID = 1L
    }
}