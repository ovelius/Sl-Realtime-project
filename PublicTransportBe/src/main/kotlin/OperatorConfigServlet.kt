import com.google.protobuf.util.JsonFormat
import db.DaggerDatabaseComponent
import db.OperatorConfigDb.Companion.listAllFromDb
import jakarta.servlet.ServletException
import jakarta.servlet.annotation.WebServlet
import jakarta.servlet.http.HttpServlet
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import se.locutus.proto.Ng.ResRobotOperatorEnum
import java.sql.Connection
import javax.inject.Provider

@WebServlet(urlPatterns = ["/operators"])
class OperatorConfigServlet : HttpServlet() {
    val connection: Provider<Connection>

    init {
        val component = DaggerDatabaseComponent.create()
        connection = component.getConnectionProvider()
    }

    @kotlin.Throws(ServletException::class, java.io.IOException::class)
    protected override fun doGet(request: HttpServletRequest?, response: HttpServletResponse) {
        val json = JsonFormat.printer()
        val map = mutableMapOf<ResRobotOperatorEnum, String>()
        connection.get().use {
            for (item in listAllFromDb(it)) {
                map[item.key] = json.print(item.data)
            }
        }
        val unconfigured = mutableListOf<ResRobotOperatorEnum>()
        for (op in ResRobotOperatorEnum.entries) {
            if (!map.containsKey(op)) {
                unconfigured.add(op)
            }
        }
        request!!.setAttribute("operatorData", map)
        request!!.setAttribute("unconfigured", unconfigured)
        request.getRequestDispatcher("./operators.jsp").forward(request, response)
    }
}