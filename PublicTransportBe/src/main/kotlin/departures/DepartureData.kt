package departures

import se.locutus.proto.Ng
import se.locutus.proto.Ng.NgTrafficType
import java.time.Clock
import java.time.Instant
import java.util.Date
import java.util.function.Predicate


class SingleDepartureData(resRobotData: ResRobotDeparture) {
    private val lineNumber : String
    val lineId : String
    private val destination : String
    val directionFlag : String
    val trafficType : NgTrafficType
    private val departureTime : Date
    private val realtimeDeparture : Date?

    init {
        lineNumber = resRobotData.ProductAtStop.displayNumber
        lineId = resRobotData.ProductAtStop.lineId
        directionFlag = resRobotData.directionFlag
        destination = sanitizeDirection(resRobotData.direction)
        trafficType = checkNotNull(trafficTypesCatCode[resRobotData.ProductAtStop.catCode]) {
            "Unmapped traffic type ${resRobotData.ProductAtStop.catCode}"
        }
        departureTime = resRobotTimeConvert(resRobotData.date, resRobotData.time)
        realtimeDeparture = if (resRobotData.rtDate != null && resRobotData.rtTime != null) (resRobotTimeConvert(resRobotData.rtDate, resRobotData.rtTime)) else null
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

    fun toDepartureData() : Ng.DepartureData {
        return Ng.DepartureData.newBuilder()
            .setCanonicalName(getCanonicalName())
            .setGroupOfLineId(getLineId())
            .setDirectionId(getDirectionId())
            .setTrafficType(trafficType)
            .build()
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
            list.add(SingleDepartureData(departure))
        }
        departures = list.toList()
    }

    override fun toString(): String {
        return "DepartureData(createdAt=$createdAt, sid='$sid', departuresSize=${departures.size})"
    }
}