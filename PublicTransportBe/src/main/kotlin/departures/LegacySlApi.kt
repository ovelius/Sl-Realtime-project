package departures

import calculateDistanceInMeters
import com.google.common.cache.CacheLoader
import se.locutus.proto.Ng
import se.locutus.proto.Ng.NgTrafficType
import se.locutus.proto.Ng.StopData
import java.sql.ResultSet

val extraSlGroupOfLineSelectors = mapOf(
    "tunnelbanans blå linje".hashCode() to listOf("10", "11"),
    "tunnelbanans röda linje".hashCode() to listOf("13", "14"),
    "tunnelbanans gröna linje".hashCode() to listOf("17", "18", "19"),
    "Pendeltåg".hashCode() to listOf("40", "41", "41X", "42", "42X", "43", "43X", "44", "48")
)

fun hasLegacyTrafficType(type : NgTrafficType, types : Int) : Boolean {
    return when(type) {
        NgTrafficType.METRO -> types and 0x2 == 0x2
        NgTrafficType.TRAIN -> types and 0x4 == 0x4
        NgTrafficType.TRAM -> types and 0x8 == 0x8
        NgTrafficType.BUS -> types and 0x10 == 0x10
        else -> false
    }
}

class LegacyStop(rs : ResultSet) {
    val sid : Long
    val name : String
    val cName : String
    val lat : Double
    val lng : Double
    val trafficTypes: Int
    init {
        name = rs.getString("name")
        cName = rs.getString("specificName")
        sid = rs.getLong("sid")
        lat = rs.getDouble("lat")
        lng = rs.getDouble("lng")
        trafficTypes = rs.getInt("trafficTypes")
    }

    override fun toString(): String {
        return "LegacyStop(sid=$sid, name='$name', cName='$cName', lat=$lat, lng=$lng)"
    }

    fun distanceTo(other : Ng.StopData) : Double {
        return calculateDistanceInMeters(lat, lng, other.lat, other.lng)
    }
}

data class MatchScore(val score : Double, val desc : String) {
    override fun toString(): String {
        return "(score=$score, desc='$desc')"
    }
}

val scoreMap = mapOf(
    Ng.NgTrafficType.METRO to 1.0,
    Ng.NgTrafficType.TRAIN to 0.5,
    Ng.NgTrafficType.BUS to 0.3,
    Ng.NgTrafficType.TRAM to 0.2,
)

fun sanitizeName(name : String) : String {
    return name.replace(" kn", "").replace("T-bana ", "")
}

fun sanitizeSearchQuery(name : String) : String {
    val separator = name.indexOf("/")
    if (separator > 1) {
        return name.substring(0, separator-1)
    }
    return name
}

fun sanitizeBetweenParanthesis(name : String) : String {
    val start = name.indexOf("(")
    val end = name.indexOf(")")
    if (start > 0 && end > start) {
        return "(" + name.substring(start + 1, end)
    }
    return name
}

fun scoreLegacyStop(legacy : LegacyStop, newStop : Ng.StopData) : List<MatchScore> {
    val list = mutableListOf<MatchScore>()
    val distance = legacy.distanceTo(newStop)

    var distanceScore = 1.1 - (distance/1200.0)

    val name = sanitizeName(newStop.canonicalName)
    if (name == legacy.cName) {
        list.add(MatchScore(1.0, "Exact name match!"))
    }

    list.add(MatchScore(distanceScore, "Distance: $distance"))

    if (newStop.metaStop) {
        list.add(MatchScore(0.2, "MetaStop boost"))
    }

    if (newStop.canonicalName.contains("T-bana")) {
        if (!hasLegacyTrafficType(Ng.NgTrafficType.METRO, legacy.trafficTypes)) {
            list.add(MatchScore(-0.4, "T-Bana stop can only match legacy with metro in it!"))
        } else {
            list.add(MatchScore(0.4, "T-Bana in the name with Legacy having METRO"))
        }
    }

    for (type in listOf(Ng.NgTrafficType.METRO, Ng.NgTrafficType.TRAIN, Ng.NgTrafficType.BUS, Ng.NgTrafficType.TRAM)) {
        if (hasLegacyTrafficType(type, legacy.trafficTypes)) {
            val score = scoreMap[type]!!
            if (!newStop.trafficTypeList.contains(type)) {
               list.add(MatchScore(-score, "NOT matching $type"))
            } else {
               list.add(MatchScore(+score, "Matching $type"))
            }
        }
    }
    return list
}

data class PickedBest(val stopData : StopData, val score : Double, val matchers : List<MatchScore>) {
    override fun toString(): String {
        return "PickedBest(stopData=${stopData.canonicalName}, score=$score, matchers=$matchers)"
    }
}

fun findBestMatch(legacy: LegacyStop, stopList : List<StopData>) : PickedBest {
    check(stopList.isNotEmpty())

    var best : PickedBest? = null

    for (stop in stopList) {
        val scores = scoreLegacyStop(legacy, stop)
        var sum = 0.0
        for (score in scores) {
            sum += score.score
        }

        if (best == null || best.score < sum) {
            best = PickedBest(stop, sum, scores)
        }
    }
    return checkNotNull(best) { "must have one match... "}
}

class Loader() : CacheLoader<Long, Ng.SiteId>() {
    override fun load(key: Long): Ng.SiteId {
        TODO("Not yet implemented")
    }
}