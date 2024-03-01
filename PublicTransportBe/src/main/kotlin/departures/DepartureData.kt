package departures

import main.ConfigProvider
import com.google.common.base.Function
import db.OperatorConfigDb
import mu.KLogging
import se.locutus.proto.Ng
import se.locutus.proto.Ng.NgTrafficType
import se.locutus.proto.Ng.ResRobotOperatorEnum
import se.locutus.proto.Ng.TrafficMetaData
import se.locutus.reportStat
import java.time.Clock
import java.time.Instant
import java.util.Date


typealias DepartureNameReplacer = (operator: ResRobotOperatorEnum, trafficType: NgTrafficType,  @JvmSuppressWildcards String) -> String
typealias StopDepartureCacheLoader = (sid:  @JvmSuppressWildcards String, canonicalName :  @JvmSuppressWildcards String) -> Ng.DepartureData?

fun fallBackMetaDataKey(trafficType: NgTrafficType) : String {
    return "Main_${trafficType}"
}

fun primaryMetaDataKey(trafficType: NgTrafficType, lineNumber: String) : String {
    return "${trafficType}_${lineNumber}"
}

fun directionId(singleDepartureData : SingleDepartureData) : Int {
    return singleDepartureData.directionFlag.toIntOrNull() ?: singleDepartureData.directionFlag.hashCode()
}

fun reverseDirectionId(directionId : Int) : String {
    return directionId.toString()
}

class SingleDepartureData(val createdAt : Instant, resRobotData: ResRobotDeparture, destinationNameReplacer: DepartureNameReplacer) {
    companion object: KLogging()

    val lineNumber : String
    val lineId : String
    val destination : String
    val directionFlag : String
    val trafficType : NgTrafficType
    val operatorEnum : ResRobotOperatorEnum
    val departureTime : Date
    val realtimeDeparture : Date?
    private val operator: String

    init {
        lineNumber = resRobotData.ProductAtStop.displayNumber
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
        operatorEnum = maybeOperator
        destination = destinationNameReplacer(operatorEnum, trafficType, resRobotData.direction)
        departureTime = resRobotTimeConvert(resRobotData.date, resRobotData.time)
        realtimeDeparture = if (resRobotData.rtDate != null && resRobotData.rtTime != null) (resRobotTimeConvert(resRobotData.rtDate, resRobotData.rtTime)) else null
    }

    fun isRealtime() : Boolean {
        return realtimeDeparture != null
    }

    override fun toString(): String {
        return "SingleDepartureData(lineNumber='$lineNumber', destination='$destination', trafficType=$trafficType, departureTime=$departureTime, realtimeDeparture=$realtimeDeparture)"
    }

    private fun shouldUseLineNumber() : Boolean {
        if (lineNumber.isEmpty() || lineNumber == ".") {
            return false
        }
        if (trafficType == NgTrafficType.SPEED_TRAIN) {
            return false
        }
        if (lineNumber.length >= 4) {
            return false
        }
        if (lineNumber.length >= 3) {
            if (trafficType == NgTrafficType.TRAIN) {
                return false
            }
            if (trafficType == NgTrafficType.REGIONAL_TRAIN) {
                return false
            }
        }
        return true
    }

    fun getCanonicalName() : String {
        if (!shouldUseLineNumber()) {
            return destination
        }
        return "$lineNumber $destination"
    }

    fun getLineId() : Int {
        if (!shouldUseLineNumber()) {
            return destination.hashCode()
        }
        return lineNumber.hashCode()
    }

    fun getDirectionId() : Int {
        return directionId(this)
    }

    data class KeyedTrafficMetaData(val key : String, val trafficMetaData :TrafficMetaData) { }

    fun findMetaDataConfig(cache : Function<ResRobotOperatorEnum, OperatorConfigDb>) : KeyedTrafficMetaData? {
        val config = cache.apply(operatorEnum)
        val primaryKey = primaryConfigurationKey()
        val secondaryKey = secondaryConfigurationKey()
        if (config.persisted) {
            val configMap = config.data.departureMetadataMap
            if (configMap.containsKey(primaryKey)) {
                return KeyedTrafficMetaData(primaryKey, configMap[primaryKey]!!)
            }
            if (configMap.containsKey(secondaryKey)) {
                return KeyedTrafficMetaData(secondaryKey, configMap[secondaryKey]!!)
            }
            if (operatorEnum != ResRobotOperatorEnum.UKNOWN_OPERATOR) {
                reportStat("missing_metadata_${operatorEnum}_key_$primaryKey")
            }
        }
        return null
    }

    fun getColor(cache : Function<ResRobotOperatorEnum, OperatorConfigDb>,
                 configProvider : ConfigProvider
    ) : Int {
        val metaDatafromDb = findMetaDataConfig(cache)
        val colorFromConfig = configProvider.colorFromConfig(operatorEnum, primaryConfigurationKey())

        if (metaDatafromDb != null) {
            return metaDatafromDb.trafficMetaData.color
        }

        if (colorFromConfig != null) {
            return colorFromConfig
        }
        // TODO: Use better default color here?
        return 0
    }

    fun toDepartureData(cache : Function<ResRobotOperatorEnum, OperatorConfigDb>,
                        configProvider : ConfigProvider
    ) : Ng.DepartureData {
        return Ng.DepartureData.newBuilder()
            .setCanonicalName(getCanonicalName())
            .setOperator(operatorEnum)
            .setOperatorName(operator)
            .setIsRealtime(isRealtime())
            .setGroupOfLineId(getLineId())
            .setColor(getColor(cache, configProvider))
            .setDirectionId(getDirectionId())
            .setTrafficType(trafficType)
            .build()
    }

    // How we should appear in the TrafficMetaData configuration.
    // Primary key identifies a specific line for a specific operator.
    private fun primaryConfigurationKey() : String {
        return if (shouldUseLineNumber()) {
            primaryMetaDataKey(trafficType, lineNumber)
        } else {
            "$trafficType"
        }
    }
    // Secondary key is more generic & fallback.
    private fun secondaryConfigurationKey() : String {
        return fallBackMetaDataKey(trafficType)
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

class DepartureData(sid : String, resRobotData: ResRobotData, clock: Clock, destinationNameReplacer: DepartureNameReplacer) {
    val createdAt : Instant
    val sid : String
    val departures:  List<SingleDepartureData>

    init {
        createdAt = clock.instant()
        this.sid = sid
        val list = mutableListOf<SingleDepartureData>()
        for (departure in resRobotData.Departure) {
            // Save the departure here in case of 740020991_direction_Gåshaga_displayNumber5_missing_direction_flag
            // TODO: Make this work.
            if (!validateResRobotData(sid, departure, null, "empty")) {
                continue
            }

            list.add(SingleDepartureData(createdAt, departure, destinationNameReplacer))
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