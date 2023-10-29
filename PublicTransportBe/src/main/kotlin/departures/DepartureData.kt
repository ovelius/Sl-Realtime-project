package departures

import com.google.common.base.Function
import db.DepartureMetaData
import mu.KLogging
import se.locutus.proto.Ng
import se.locutus.proto.Ng.NgTrafficType
import se.locutus.proto.Ng.ResRobotOperatorEnum
import se.locutus.reportStat
import java.time.Clock
import java.time.Instant
import java.util.Date

fun fallBackMetaDataKey(operatorEnum: ResRobotOperatorEnum, trafficType: NgTrafficType) : String {
    return "${operatorEnum}_${trafficType}"
}

class SingleDepartureData(val createdAt : Instant, resRobotData: ResRobotDeparture) {
    companion object: KLogging()

    private val lineNumber : String
    val lineId : String
    private val destination : String
    val directionFlag : String
    val trafficType : NgTrafficType
    val operatorEnum : ResRobotOperatorEnum
    val departureTime : Date
    val realtimeDeparture : Date?
    private val operator: String

    init {
        lineNumber = resRobotData.ProductAtStop.displayNumber
        destination = sanitizeDirection(replaceStrangeStrings(resRobotData.direction))
        trafficType = checkNotNull(trafficTypesCatCode[resRobotData.ProductAtStop.catCode]) {
            "Unmapped traffic type ${resRobotData.ProductAtStop.catCode}"
        }
        directionFlag = checkNotNull(resRobotData.directionFlag) {
            "Missing directionFlag: ${getCanonicalName()}"
        }
        lineId = checkNotNull(resRobotData.ProductAtStop.lineId) {
            "Missing lineId: ${getCanonicalName()}"
        }
        operator = resRobotData.ProductAtStop.operator
        val code = resRobotData.ProductAtStop.operatorCode
        var maybeOperator = ResRobotOperatorEnum.forNumber(code)
        if (maybeOperator == null) {
            reportStat("unknown_operator_${code}_name_${operator}")
            maybeOperator = ResRobotOperatorEnum.UKNOWN_OPERATOR
        }
        operatorEnum = checkNotNull(maybeOperator) {
            "Unknown operatorCode ${resRobotData.ProductAtStop.operatorCode} named $operator"
        }
        departureTime = resRobotTimeConvert(resRobotData.date, resRobotData.time)
        realtimeDeparture = if (resRobotData.rtDate != null && resRobotData.rtTime != null) (resRobotTimeConvert(resRobotData.rtDate, resRobotData.rtTime)) else null
    }

    fun isRealtime() : Boolean {
        return realtimeDeparture != null
    }

    override fun toString(): String {
        return "SingleDepartureData(lineNumber='$lineNumber', destination='$destination', trafficType=$trafficType, departureTime=$departureTime, realtimeDeparture=$realtimeDeparture)"
    }

    fun getCanonicalName() : String {
        if (lineNumber.isEmpty() || lineNumber == ".") {
            return destination
        }
        return "$lineNumber $destination"
    }

    fun getLineId() : Int {
        return lineId.toIntOrNull() ?: lineId.hashCode()
    }

    fun getDirectionId() : Int {
        return directionFlag.toIntOrNull() ?: directionFlag.hashCode()
    }

    fun getColor(cache : Function<String, DepartureMetaData>) : Int {
        val primaryKey = primaryConfigurationKey()
        val secondaryKey = secondaryConfigurationKey()

        val primaryConfig = cache.apply(primaryKey)
        if (primaryConfig.persisted) {
            return primaryConfig.data.color
        }

        val secondaryConfig = cache.apply(secondaryKey)
        if (secondaryConfig.persisted) {
            return secondaryConfig.data.color
        }
        // Report missing data if we know the operator.
        if (operatorEnum != ResRobotOperatorEnum.UKNOWN_OPERATOR) {
            reportStat("missing_metadata_$primaryKey")
        }
        return 0
    }

    fun toDepartureData(cache : Function<String, DepartureMetaData>) : Ng.DepartureData {
        return Ng.DepartureData.newBuilder()
            .setCanonicalName(getCanonicalName())
            .setOperator(operatorEnum)
            .setOperatorName(operator)
            .setGroupOfLineId(getLineId())
            .setColor(getColor(cache))
            .setDirectionId(getDirectionId())
            .setTrafficType(trafficType)
            .build()
    }

    // How we should appear in the TrafficMetaData configuration.
    // Primary key identifies a specific line for a specific operator.
    private fun primaryConfigurationKey() : String {
        return "${operatorEnum}_${trafficType}_${lineNumber}"
    }
    // Secondary key is more generic & fallback.
    private fun secondaryConfigurationKey() : String {
        return fallBackMetaDataKey(operatorEnum, trafficType)
    }

    fun computeMinuteString(clock : Clock) : String {
        val seconds = secondsUntilDeparture(clock, this)
        if (seconds <= 55) {
            return "Nu"
        }
        val realtimeEnding = if (isRealtime()) "" else "."
        if (seconds < 90) {
            return "1 min$realtimeEnding"
        }
        if (seconds < 150) {
            return "2 min$realtimeEnding"
        }
        val minutes = seconds/60
        return "$minutes min$realtimeEnding"
    }
}

class DepartureData(sid : String, resRobotData: ResRobotData, clock: Clock) {
    val createdAt : Instant
    val sid : String
    val departures:  List<SingleDepartureData>

    init {
        createdAt = clock.instant()
        this.sid = sid
        val list = mutableListOf<SingleDepartureData>()
        for (departure in resRobotData.Departure) {
            if (!validateResRobotData(sid, departure)) {
                continue
            }

            list.add(SingleDepartureData(createdAt, departure))
        }
        departures = list.toList()
    }

    fun secondsSinceLoaded(clock : Clock) : Long {
        return (clock.instant()!!.epochSecond - createdAt.epochSecond)
    }

    override fun toString(): String {
        return "DepartureData(createdAt=$createdAt, sid='$sid', departuresSize=${departures.size})"
    }
}