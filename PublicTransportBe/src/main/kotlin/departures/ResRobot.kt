package departures

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import se.locutus.proto.Ng.NgTrafficType
import java.text.SimpleDateFormat
import java.util.*

@Serializable
data class ProductAtStop(val displayNumber : String, val catCode : Int)

@Serializable
data class ResRobotDeparture(
    val ProductAtStop: ProductAtStop,
    val direction: String,
    val directionFlag: String,
    val time: String,
    val rtTime: String? = null,
    val date: String,
    val rtDate: String? = null,
)
@Serializable
data class ResRobotData(val Departure: List<ResRobotDeparture>)

fun fromJsonToResRobotData(json : String) : ResRobotData {
    val format = Json { ignoreUnknownKeys = true }
    return format.decodeFromString<ResRobotData>(json)
}

// https://www.trafiklab.se/api/trafiklab-apis/resrobot-v21/common/
val trafficTypes = mapOf(
    1 to NgTrafficType.TRAIN, // Should be high speed train.
    2 to NgTrafficType.TRAIN,
    3 to NgTrafficType.BUS, // Fast busses.
    4 to NgTrafficType.TRAIN, // Regional trains
    5 to NgTrafficType.METRO,
    6 to NgTrafficType.TRAM,
    7 to NgTrafficType.BUS,
    8 to NgTrafficType.BOAT,
    8 to NgTrafficType.BUS, // Taxi... WTF?
)

fun sanitizeDirection(direction : String) : String {
    val indexOfSeparator = direction.indexOf(" (")
    if (indexOfSeparator > 0) {
        return direction.substring(0, indexOfSeparator)
    }
    return direction
}

// https://www.trafiklab.se/api/trafiklab-apis/resrobot-v21/timetables/
fun resRobotTimeConvert(date : String, time : String) : Date {
    return format.get().parse("$date $time")
}

private var format: ThreadLocal<SimpleDateFormat> = object : ThreadLocal<SimpleDateFormat>() {
    override fun initialValue(): SimpleDateFormat {
        return SimpleDateFormat("yyyy-MM-dd HH:mm")
    }
}