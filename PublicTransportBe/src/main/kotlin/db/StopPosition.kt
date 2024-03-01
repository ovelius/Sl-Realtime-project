package db

import se.locutus.proto.Ng
import se.locutus.proto.Ng.DepartureData
import se.locutus.proto.Ng.NgTrafficType
import se.locutus.proto.Ng.SiteId
import se.locutus.proto.Ng.StopData
import se.locutus.reportStat
import java.sql.Connection
import java.sql.ResultSet

val QUERY_POSITION = "SELECT * FROM stop_position WHERE lng > ? AND lng < ? AND lat > ? AND lat < ?;"
val QUERY_SID_BY_DEPARTURE = "SELECT sid FROM stop_departures WHERE canonical_name = ?"

fun queryByLocationBox(connection: Connection,
                       lng1 : Double, lng2 : Double, lat1 : Double, lat2 : Double) = buildList<StopPosition> {
    check(lng2 > lng1) { "lng1 must be smaller than lng2!"}
    check(lat2 > lat1) { "lat1 must be smaller than lat2!"}

    val statement = connection.prepareCall(QUERY_POSITION)
    statement.setDouble(1, lng1)
    statement.setDouble(2, lng2)
    statement.setDouble(3, lat1)
    statement.setDouble(4, lat2)

    val rs = statement.executeQuery()
    while (rs.next()) {
        add(StopPosition(rs))
    }
}

fun queryByDepartureName(connection: Connection, canonicalName: String) = buildList<StopPosition>{
    val statement = connection.prepareCall(QUERY_SID_BY_DEPARTURE)
    statement.setString(1, canonicalName)
    val rs = statement.executeQuery()
    while (rs.next()) {
        add(StopPosition(rs.getString(1), connection))
    }
}

class StopPosition(val sid : String) {
    companion object {
        val CREATE_FROM_DB = "SELECT * FROM stop_position WHERE sid = ?"
        val CREATE_TABLE = """CREATE TABLE IF NOT EXISTS stop_position 
            (sid VARCHAR(100) NOT NULL,
            PRIMARY KEY(sid),
            name VARCHAR(50) NOT NULL,
            lng DOUBLE NOT NULL,
            lat DOUBLE NOT NULL,
            trafficTypes INT NOT NULL) """
        val TRY_CREATE_INDEX = "CREATE INDEX position_by_location ON stop_position (lng, lat);"
        val DROP_TABLE = "DROP TABLE stop_position;"

        val CREATE_DEPATURE_TABLE = """CREATE TABLE IF NOT EXISTS stop_departures
            (sid VARCHAR(100) NOT NULL,
            canonical_name VARCHAR(200) NOT NULL,
            PRIMARY KEY(sid, canonical_name),
            departure_data VARBINARY (10000) NOT NULL)"""
        val DROP_DEPARTURE_TABLE = "DROP TABLE stop_departures;"
        val QUERY_DEPARTURES = "SELECT * FROM stop_departures WHERE sid = ?"
        val INSERT_NG_DEPARTURE = "INSERT INTO stop_departures (sid,canonical_name, departure_data) VALUES(?, ?, ?)"
        val UPDATE_NG_DEPARTURE = "UPDATE stop_departures SET departure_data = ? WHERE sid = ? AND canonical_name = ?"

        val INSERT =
            "INSERT INTO stop_position (sid,name,lng,lat,trafficTypes) VALUES (?,?,?,?,?);"
        val UPDATE = "UPDATE stop_position SET name = ?, lng = ?, lat = ?, trafficTypes = ? WHERE sid = ?";
        const val META_STOP_BIT = 24
    }

    var name = ""
    var lng = 0.0
    var lat = 0.0
    var trafficTypes : Int = 0
    var persisted : Boolean = false
        private set

    // If loaded from db, store here.
    var inMemoryDepartures : Map<String, DepartureData> = emptyMap()

    constructor(sid: String, connection: Connection) :this(sid) {
        val statement = connection.prepareCall(CREATE_FROM_DB)
        statement.setString(1, sid)
        val rs = statement.executeQuery()
        if (rs.next()) {
            setFromResultSet(rs)
        }
    }

    constructor(rs : ResultSet) :this(rs.getString("sid")) {
        setFromResultSet(rs)
    }

    private fun setFromResultSet(rs : ResultSet) {
        name = rs.getString("name")
        lat = rs.getDouble("lat")
        lng = rs.getDouble("lng")
        trafficTypes = rs.getInt("trafficTypes")
        persisted = true
    }

    constructor(sid: String, name : String, lat :Double, lng: Double) :this(sid) {
        this.name = name
        this.lat = lat
        this.lng = lng
    }

    fun addTrafficType(trafficType: Ng.NgTrafficType) {
        val shiftNumber = trafficType.number - 1
        check(shiftNumber>= 0) {
            "Can't add traffic type $trafficType"
        }
        this.trafficTypes = this.trafficTypes or  (1 shl shiftNumber)
    }

    fun setMetaStop() {
        this.trafficTypes = this.trafficTypes or  (1 shl META_STOP_BIT)
    }

    fun isMetaStop() : Boolean {
        val trafficMask = (1 shl META_STOP_BIT)
        return this.trafficTypes and trafficMask == trafficMask
    }

    fun hasTrafficType(trafficType: Ng.NgTrafficType) : Boolean {
        val shiftNumber = trafficType.number - 1
        val trafficMask = (1 shl shiftNumber)
        return this.trafficTypes and trafficMask == trafficMask
    }

    fun listAllTrafficTypes() : Set<Ng.NgTrafficType> {
        val set = mutableSetOf<NgTrafficType>()
        for (type in Ng.NgTrafficType.entries) {
            if (type == Ng.NgTrafficType.UNRECOGNIZED || type == NgTrafficType.UNKNOWN_TRAFFIC_TYPE) continue
            if (hasTrafficType(type)) {
                set.add(type)
            }
        }
        return set
    }

    fun persistToDb(connection: Connection) : StopPosition {
        check(!persisted) {"Can not save to DB if already persisted!" }
        val statement = connection.prepareStatement(INSERT)
        statement.setString(1, sid)
        statement.setString(2, name)
        statement.setDouble(3, lng)
        statement.setDouble(4, lat)
        statement.setInt(5, trafficTypes)

        if (statement.executeUpdate() != 1) {
            throw IllegalStateException("Expected 1 row to be updated.");
        }
        persisted = true
        return this
    }

    fun updateToDb(connection: Connection) {
        check(persisted) {"Can not update in DB if not persisted!" }
        val statement = connection.prepareStatement(UPDATE)
        statement.setString(1, name)
        statement.setDouble(2, lng)
        statement.setDouble(3, lat)
        statement.setInt(4, trafficTypes)
        statement.setString(5, sid)

        if (statement.executeUpdate() != 1) {
            throw IllegalStateException("Expected 1 row to be updated.");
        }
    }

    fun maybeUpdateDepartures(connection: Connection, departures :List<DepartureData>) : Int {
        var departureMap = inMemoryDepartures.toMutableMap()
        if (departureMap.isEmpty()) {
            departureMap = getAllDepartures(connection).toMutableMap()
        }

        var added = 0
        for (departure in departures) {

            var updatedRequired = false

            if (departureMap.containsKey(departure.canonicalName)) {
                val oldData = departureMap[departure.canonicalName]
                if (oldData!! == departure) {
                    continue
                } else {
                    reportStat("updating_existing_departure")
                }
                updatedRequired = true
            }

            departureMap[departure.canonicalName] = departure

            added += if (updatedRequired) {
                val update = connection.prepareStatement(UPDATE_NG_DEPARTURE).apply {
                    setBytes(1, departure.toByteArray())
                    setString(2, sid)
                    setString(3, departure.canonicalName)
                }
                update.executeUpdate()
            } else {
                val insert = connection.prepareStatement(INSERT_NG_DEPARTURE).apply {
                    setString(1, sid)
                    setString(2, departure.canonicalName)
                    setBytes(3, departure.toByteArray())
                }
                insert.executeUpdate()
            }
            // Added to map.
            departureMap[departure.canonicalName] = departure
        }
        if (added > 0) {
            inMemoryDepartures = departureMap.toMap()
        }
        return added
    }

    fun getAllDepartures(connection: Connection) : Map<String, DepartureData> {
        val departureMap = mutableMapOf<String, DepartureData>()
        val statement = connection.prepareStatement(QUERY_DEPARTURES).apply {
            setString(1, sid)
        }
        val result = statement.executeQuery()
        while (result.next()) {
            val data = DepartureData.parseFrom(result.getBytes("departure_data"))
            val name = result.getString("canonical_name")
            departureMap[name] = data
        }
        this.inMemoryDepartures = departureMap
        return departureMap
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false
        other as StopPosition
        return sid == other.sid
    }

    override fun hashCode(): Int {
        return sid.hashCode()
    }

    fun maybeUpdateWithInfoFrom(other : StopPosition) : Boolean {
        assert(sid === other.sid) {"Can only compare with same SID!"}
        val sameInfo = (name === other.name && lat == other.lat && lng == other.lng
                && trafficTypes == other.trafficTypes)
        if (sameInfo) return false

        name = other.name
        lat = other.lat
        lng = other.lng
        trafficTypes = other.trafficTypes

        return true
    }

    fun toStopData() : StopData {
        val display = if (name.contains("(")) name.substring(0, name.indexOf("(")) else name

        return StopData.newBuilder()
            .addAllTrafficType(listAllTrafficTypes())
            .setLng(lng)
            .setLat(lat)
            .setMetaStop(isMetaStop())
            .setCanonicalName(name)
            .setDisplayName(display)
            .setSite(SiteId.newBuilder().setStrSiteId(sid))
            .build()
    }

    override fun toString(): String {
        return "StopPosition(sid='$sid', name='$name', lng=$lng, lat=$lat, trafficTypes=$trafficTypes)"
    }
}