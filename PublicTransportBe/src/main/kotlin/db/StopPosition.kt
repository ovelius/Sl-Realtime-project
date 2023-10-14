package db

import java.sql.Connection

class StopPosition(val sid : String) {
    companion object {
        val CREATE_FROM_DB = "SELECT * FROM stop_position WHERE sid = ?"
        val CREATE_TABLE = """CREATE TABLE IF NOT EXISTS stop_position 
            (sid VARCHAR(100) NOT NULL,
            PRIMARY KEY(sid),
            name VARCHAR(50) NOT NULL,
            specificName VARCHAR(100) NOT NULL,
            lng DOUBLE NOT NULL,
            lat DOUBLE NOT NULL,
            box VARCHAR(200) NOT NULL,
            trafficTypes INT NOT NULL) """
        val DROP_TABLE = "DROP TABLE stop_position;"
        val CREATE_DEPATURE_TABLE = """CREATE TABLE IF NOT EXISTS stop_departures
            (sid VARCHAR(100) NOT NULL,
            canonical_name VARCHAR(100) NOT NULL,
            PRIMARY KEY(sid, canonical_name),
            departure_data VARBINARY (10000) NOT NULL)"""
        val DROP_DEPARTURE_TABLE = "DROP TABLE stop_departures;"
        val INSERT =
            "INSERT INTO stop_position (sid,name,specificName,lng,lat,box,trafficTypes) VALUES (?,?,?,?,? ,?,?);"
        val UPDATE = "UPDATE stop_position SET name = ?, specificName = ?, lng = ?, lat = ?,  box = ?, trafficTypes = ? WHERE sid = ?";
    }

    var name = ""
    var specificName = ""
    var lng = 0.0
    var lat = 0.0
    var box = ""
    var trafficTypes : Int = 0
    var persisted : Boolean = false
        private set

    constructor(sid: String, connection: Connection) :this(sid) {
        val statement = connection.prepareCall(CREATE_FROM_DB)
        statement.setString(1, sid)
        val rs = statement.executeQuery()
        if (rs.next()) {
            name = rs.getString("name")
            specificName = rs.getString("specificName")
            lat = rs.getDouble("lat")
            lng = rs.getDouble("lng")
            box = rs.getString("box")
            trafficTypes = rs.getInt("trafficTypes")
            persisted = true
        }
    }

    constructor(sid: String, name : String, specificName :String, lat :Double, lng: Double, box : String) :this(sid) {
        this.name = name
        this.specificName = specificName
        this.lat = lat
        this.lng = lng
        this.box = box
    }

    fun addTrafficType(trafficType:Int) {
        this.trafficTypes = this.trafficTypes or trafficTypes
    }

    fun persistToDb(connection: Connection) {
        check(!persisted) {"Can not save to DB if already persisted!" }
        val statement = connection.prepareStatement(INSERT)
        statement.setString(1, sid)
        statement.setString(2, name)
        statement.setString(3, specificName)
        statement.setDouble(4, lng)
        statement.setDouble(5, lat)
        statement.setString(6, box)
        statement.setInt(7, trafficTypes)

        if (statement.executeUpdate() != 1) {
            throw IllegalStateException("Expected 1 row to be updated.");
        }
        persisted = true
    }

    fun updateToDb(connection: Connection) {
        check(persisted) {"Can not update in DB if not persisted!" }
        val statement = connection.prepareStatement(UPDATE)
        statement.setString(1, name)
        statement.setString(2, specificName)
        statement.setDouble(3, lng)
        statement.setDouble(4, lat)
        statement.setString(5, box)
        statement.setInt(6, trafficTypes)
        statement.setString(7, sid)

        if (statement.executeUpdate() != 1) {
            throw IllegalStateException("Expected 1 row to be updated.");
        }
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
}