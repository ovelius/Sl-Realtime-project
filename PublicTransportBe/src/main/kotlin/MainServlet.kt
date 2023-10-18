package se.locutus


import MainComponent
import MainHandler
import jakarta.servlet.ServletException
import jakarta.servlet.annotation.WebServlet
import jakarta.servlet.http.HttpServlet
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import se.locutus.proto.Ng


@WebServlet(urlPatterns = arrayOf("/"))
class MainServlet : HttpServlet() {
    @kotlin.Throws(ServletException::class, java.io.IOException::class)
    protected override fun doGet(request: HttpServletRequest?, response: HttpServletResponse) {
        val p : MainComponent = DaggerMainComponent.create()

        val handler = p.getMainHandler()

        val res = handler.handleRequest(Ng.RequestData.getDefaultInstance())

        response.getWriter().append("Hello! Is Gradle working for you? ${res}\n")
    }

    @kotlin.Throws(ServletException::class, java.io.IOException::class)
    protected override fun doPost(request: HttpServletRequest?, response: HttpServletResponse) {
        doGet(request, response)
    }

    companion object {
        private const val serialVersionUID = 1L
    }
}