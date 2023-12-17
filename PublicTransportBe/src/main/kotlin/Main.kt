import com.google.protobuf.util.JsonFormat
import db.StopPosition
import departures.*
import se.locutus.proto.Ng
import se.locutus.proto.Ng.RequestData
import se.locutus.proto.Ng.ServerSideConfig
import se.locutus.proto.Ng.StopData
import se.locutus.proto.Ng.TrafficMetaData
import java.net.URI
import java.sql.Connection
import java.sql.DriverManager
import java.sql.ResultSet
import java.text.SimpleDateFormat
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.util.*
import kotlin.math.ln

fun  stopSearch(q : String) : RequestData {
    return Ng.RequestData.newBuilder()
        .setStopSearchRequest(Ng.StopSearchRequest.newBuilder().setQuery(q))
        .build()
}

fun realConnection() : Connection {
    val jdbcUrl = "jdbc:mysql://anka.locutus.se:3307/sl"
     return DriverManager
        .getConnection(jdbcUrl, "slrealtime", "keytronic")
}

fun prepTables(connection: Connection) {
    connection.createStatement().executeUpdate(StopPosition.CREATE_TABLE)
    connection.createStatement().executeUpdate(StopPosition.TRY_CREATE_INDEX)
    connection.createStatement().executeUpdate(StopPosition.CREATE_DEPATURE_TABLE)
}




val red = "\u001b[31m"
val reset = "\u001b[0m"

fun ByteArray.toBase64(): String =
    String(Base64.getEncoder().encode(this))
fun main3(args: Array<String>) {
    val p : MainComponent = DaggerMainComponent.create()
    val handler = p.getMainHandler()

    val httpData = handler.httpBytesLoader(URI.create("https://sormlandstrafiken.se/favicon.ico"))
    println("Got these bytes: ${httpData.toBase64()} length ${httpData.size}")
    val imageData = handler.icoBytesToPng(httpData)
    println("Got these bytes as PNG: ${imageData!!.toBase64()} length ${imageData!!.size}")
}

fun checkHasDepartures(sid : Long, connection: Connection) : Long {
    val st = connection.prepareStatement("SELECT COUNT(*) FROM departures_ng WHERE sid = ?").apply {
        setLong(1, sid)
    }
    val rs = st.executeQuery()
    if (rs.next()) {
        return rs.getLong(1)
    }
    return 0
}

fun main2(args: Array<String>) {
    println("Sanitized ${sanitizeBetweenParanthesis("Stora Essingen (Essingetorget)")} sanitize")
}
fun main(args: Array<String>) {
    val config = ConfigProvider()
    val p : MainComponent = DaggerMainComponent.create()
    val handler = p.getMainHandler()
    // prepTables(p.getConnectionProvider().get())

    val connection = realConnection()
    val st = connection.prepareStatement("SELECT * FROM position LIMIT 99999")
    val rs = st.executeQuery()

    val mapStops = mutableMapOf<Long, String>()
    var count = 0
    var alreadyMapped = 0
    var handled = 0;
    var failed= 0;

    while (rs.next()) {
        count++
        if (count++ % 200 == 0) {
            println("Count is $count")
        }
        //if (count < 7000) continue
        //if (count < 8000) { continue }

        val legacy = LegacyStop(rs)

        val existing = config.legacyMapping(legacy.sid)
        if (existing != null) {
            print(".") // already mapped =)
            alreadyMapped++
            continue
        }

        // Check only subway...
       // if (!hasLegacyTrafficType(Ng.NgTrafficType.TRAIN, legacy.trafficTypes)) {
       //     print("!t")
       //     continue
       // }

        val departures = checkHasDepartures(legacy.sid, connection)
        if (departures <= 2) {
            if (departures == 0L) {
                print("0")
            } else {
                print("!")
            }
            continue
        } else {
            println("${legacy.cName} has $departures departures")
        }

        if (count++ % 1 == 0) {
            // sanitizeSearchQuery
            // val req = stopSearch(sanitizeSearchQuery(legacy.name)) //sanitizeBetweenParanthesis(legacy.name))
            val q = sanitizeBetweenParanthesis(legacy.cName)
            println("Search query for '$q'")
            val req = stopSearch(q)
            val res = handler.handleRequest(req)

            val bestMatch = findBestMatch(legacy, res.stopSearchResponse.stopDataList)


            if (bestMatch.score < 1.0) {
                println("$red FAILED to find match for ${legacy.sid} - ${legacy.cName} (best guess was $bestMatch)")
                println("https://www.google.com/maps/@${legacy.lat},${legacy.lng},13z?entry=ttu  $reset")
                failed++
            } else {
                println("Best match for ${legacy.cName} is $bestMatch")
                mapStops[legacy.sid] = bestMatch.stopData.site.strSiteId
            }

            if (handled++ > 80) break
        }
    }

    println("\nLooped $count stops ($alreadyMapped mapped already), handled $handled failed $failed")

    for (entry in mapStops) {
        println("\"${entry.key}\": \"${entry.value}\",");
    }
}