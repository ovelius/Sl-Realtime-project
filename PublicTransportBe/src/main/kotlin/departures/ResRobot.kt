package departures

import com.google.protobuf.ByteString.Output
import db.StopPosition
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.checkerframework.checker.signature.qual.CanonicalName
import se.locutus.proto.Ng.NgTrafficType
import se.locutus.reportStat
import java.net.URI
import java.text.SimpleDateFormat
import java.util.*

private  val API_KEY = "2d20b659-eeb6-4dd4-ad62-8850e64ccc24"

fun departureBoardFUrlFor(sid : String, durationMinutes : Int) : URI {
    return URI("https://api.resrobot.se/v2.1/departureBoard?id=$sid&format=json&duration=${durationMinutes}&accessId=$API_KEY")
}

fun stopSearchUrl(q : String, maxNo : Int = 30) : URI {
    return URI("https://api.resrobot.se/v2.1/location.name?input=$q&maxNo=$maxNo&format=json&accessId=$API_KEY")
}

@Serializable
data class ProductAtStop(val displayNumber : String = "", val catCode : Int, val lineId: String? = null,
                         val operator: String, val operatorCode: Int)

@Serializable
data class ResRobotDeparture(
    val ProductAtStop: ProductAtStop,
    val direction: String,
    var directionFlag: String? = null,
    val time: String,
    val rtTime: String? = null,
    val date: String,
    val rtDate: String? = null,
) {
    override fun toString(): String {
        return "direction_${direction}_displayNumber${ProductAtStop.displayNumber}"
    }
}

@Serializable
data class ResRobotData(val Departure: List<ResRobotDeparture> = listOf())

fun validateResRobotData(stopId : String, dep : ResRobotDeparture,
                         loader : StopDepartureCacheLoader?, canonicalName: String) : Boolean {
    if (dep.directionFlag == null) {
        if (loader != null) {
            val data = loader(stopId, canonicalName)
            if (data != null) {
                reportStat("recycling_direction_id")
                dep.directionFlag = reverseDirectionId(data.directionId)
            }
        }
        reportStat("${stopId}_${dep}_missing_direction_flag")
        return false
    }
    if (dep.ProductAtStop.lineId == null) {
        reportStat("${stopId}_${dep}_missing_line_id")
        return false
    }
    if (dep.ProductAtStop.displayNumber.isEmpty()) {
        reportStat("${stopId}_${dep}_missing_display_number")
        return false
    }
    val code = trafficTypesCatCode[dep.ProductAtStop.catCode]
    if (code == null) {
        reportStat("${stopId}_${dep}_unknown_cat_code_${dep.ProductAtStop.catCode}")
        return false
    }

    return true
}

fun fromJsonToResRobotData(json : String) : ResRobotData {
    val format = Json { ignoreUnknownKeys = true }
    return format.decodeFromString<ResRobotData>(json)
}

@Serializable
data class ResRobotproductAtStop(val cls :  Int)
@Serializable
data class ResRobotStopLocation(val extId : String,
                                val name: String,
                                val lon : Double,
                                val lat : Double,
                                val meta: Boolean = false,
                                val products: Int,
                                val productAtStop: List<ResRobotproductAtStop> = listOf())

@Serializable
data class ResRobotStopLocationDelegate(val StopLocation :  ResRobotStopLocation? = null) {
    override fun equals(other: Any?): Boolean {
        if (other is ResRobotStopLocationDelegate) {
            return other.StopLocation?.extId == this.StopLocation?.extId
        }
        return false
    }

    override fun hashCode(): Int {
        return StopLocation?.extId.hashCode() ?: 0
    }
}


/*
	kotlinx.serialization.MissingFieldException: Field 'stopLocationOrCoordLocation' is required for type with serial name 'departures.ResRobotStopData', but it was missing at path: $
 */
@Serializable
data class ResRobotStopData(val stopLocationOrCoordLocation: List<ResRobotStopLocationDelegate> = emptyList())

fun fromJsonToResRobotStopData(json : String) : ResRobotStopData {
    val format = Json { ignoreUnknownKeys = true }
    return format.decodeFromString<ResRobotStopData>(json)
}

// https://www.trafiklab.se/api/trafiklab-apis/resrobot-v21/common/
val trafficTypesCatCode = mapOf(
    1 to NgTrafficType.SPEED_TRAIN, // Should be high speed train.
    2 to NgTrafficType.REGIONAL_TRAIN, // Mälartåg =(
    3 to NgTrafficType.BUS, // Fast busses.
    4 to NgTrafficType.TRAIN, // Regional trains / Pendeltåg
    5 to NgTrafficType.METRO,
    6 to NgTrafficType.TRAM,
    7 to NgTrafficType.BUS,
    8 to NgTrafficType.BOAT,
    9 to NgTrafficType.BUS, // Taxi... WTF?
)
val trafficTypesClsCode = mapOf(
    1 to NgTrafficType.SPEED_TRAIN, // Air, WTF
    2 to NgTrafficType.SPEED_TRAIN, // High speed trains.
    4 to NgTrafficType.REGIONAL_TRAIN, // Regional trains.
    8 to NgTrafficType.BUS, // Fast busses.
    16 to NgTrafficType.TRAIN, // Local trains.
    32 to NgTrafficType.METRO, // Metro.
    64 to NgTrafficType.TRAM,
    128 to NgTrafficType.BUS,
    256 to NgTrafficType.BOAT,
    512 to NgTrafficType.BUS, // Taxi... WTF?
)

fun sanitizeDirection(direction : String) : String {
    var new = direction
    val indexOfSeparator = new.indexOf(" (")
    if (indexOfSeparator > 0) {
        new = new.substring(0, indexOfSeparator)
    }
    new = replaceStrangeStrings(new)
    return new.trim()
}

fun replaceStrangeStrings(str : String) : String {
    return str.replace("T-bana ","").replace(" kn", "")
}

fun replaceSpaces(input : String) : String {
    return input.trim().replace(" +", " ");
}

// https://www.trafiklab.se/api/trafiklab-apis/resrobot-v21/timetables/
fun resRobotTimeConvert(date : String, time : String) : Date {
    return format.get().parse("$date $time")
}

fun createStopPositionFromResRobotData(data : ResRobotStopLocation) : StopPosition {
    val position = StopPosition(data.extId, data.name, data.lat, data.lon)
    for (product in data.productAtStop) {
        val type = checkNotNull(trafficTypesClsCode[product.cls]) {
            "Unmapped CLS traffic type ${product.cls}"
        }
        position.addTrafficType(type)
    }
    if (data.meta) {
        position.setMetaStop()
    }
    return position
}

private var format: ThreadLocal<SimpleDateFormat> = object : ThreadLocal<SimpleDateFormat>() {
    override fun initialValue(): SimpleDateFormat {
        val tz = TimeZone.getTimeZone("Europe/Stockholm")
        val format = SimpleDateFormat("yyyy-MM-dd HH:mm:ss")
        format.timeZone = tz
        return format
    }
}