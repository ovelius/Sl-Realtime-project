import com.google.protobuf.ByteString
import com.google.protobuf.util.JsonFormat
import db.DaggerDatabaseComponent
import db.OperatorConfigDb
import db.OperatorConfigDb.Companion.listAllFromDb
import db.addPlaceHolderMetaData
import jakarta.servlet.ServletException
import jakarta.servlet.annotation.WebServlet
import jakarta.servlet.http.HttpServlet
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import se.locutus.proto.Ng
import se.locutus.proto.Ng.ResRobotOperatorEnum
import se.locutus.proto.Ng.TrafficMetaData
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
        val operator = if (request!!.getParameter("operatorName") != null)
            ResRobotOperatorEnum.valueOf(request.getParameter("operatorName")) else  ResRobotOperatorEnum.UKNOWN_OPERATOR

        val json = JsonFormat.printer()
        val map = mutableMapOf<ResRobotOperatorEnum, String>()
        connection.get().use {
            for (item in listAllFromDb(it)) {
                if (operator != ResRobotOperatorEnum.UKNOWN_OPERATOR && item.key != operator) continue
                val data = addPlaceHolderMetaData(item.data)
                map[item.key] = json.print(data)
            }
        }
        val unconfigured = mutableListOf<ResRobotOperatorEnum>()
        for (op in ResRobotOperatorEnum.entries) {
            if (!map.containsKey(op)) {
                unconfigured.add(op)
            }
        }
        request.setAttribute("operatorData", map)
        request.setAttribute("unconfigured", unconfigured)

        // Look at single operator.
        if (operator != ResRobotOperatorEnum.UKNOWN_OPERATOR) {
            request.getRequestDispatcher("./operator.jsp").forward(request, response)
        } else {
            // List operators.
            request.getRequestDispatcher("./operators.jsp").forward(request, response)
        }
    }

    private fun tryGetColorInt(input : String) : Int {
        var intValue = 0
        intValue = try {
            input.toInt()
        } catch (e : java.lang.NumberFormatException) {
            Integer.parseInt(input, 16)
        }

        // Make sure there is alpha...
        val mask = 0xff shl  24
        if (intValue and mask == 0) {
            intValue = intValue or mask
        }
        return intValue
    }

    @kotlin.Throws(ServletException::class, java.io.IOException::class)
    protected override fun doPost(request: HttpServletRequest?, response: HttpServletResponse) {
        val operator = ResRobotOperatorEnum.valueOf(request!!.getParameter("operatorName"))

        connection.get().use {
            val config = OperatorConfigDb(operator, it)
            val builder = addPlaceHolderMetaData(config.data).toBuilder()
            val url = request.getParameter("operatorUrl")
            val departureKey = request.getParameter("departureKey")
            val departureColor = request.getParameter("departureColor")
            val departureNameReplace = request.getParameter("departureNameReplace")
            if (url != null && url.isNotEmpty()) {
                builder
                    .setFaviconBytesPng(ByteString.EMPTY)
                    .setFaviconUrl(url)
            }
            if (departureKey != null) {
                val meta: Ng.TrafficMetaData.Builder = if (builder.departureMetadataMap.containsKey(departureKey))
                    builder.departureMetadataMap[departureKey]!!.toBuilder() else TrafficMetaData.newBuilder()
                if (departureColor != null) {
                    meta.color = tryGetColorInt(departureColor)
                }
                if (departureNameReplace != null) {
                    meta.removeStringInDepartureName = departureNameReplace
                }
                builder.putDepartureMetadata(departureKey, meta.build())
            }
            config.data = builder.build()
            config.updateOrPersist(it)
        }

        response.sendRedirect("./operators?operatorName=$operator")
    }
}