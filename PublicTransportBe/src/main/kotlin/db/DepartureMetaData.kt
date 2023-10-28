package db

import se.locutus.proto.Ng
import java.sql.Connection

class DepartureMetaData(val key : String,  var data : Ng.TrafficMetaData) {

    companion object {
        val CREATE_DEPATURE_META_TABLE = """CREATE TABLE IF NOT EXISTS departure_meta
            (key VARCHAR(200) NOT NULL,
            PRIMARY KEY(key),
            data VARBINARY (10000) NOT NULL)"""
        val DROP_DEPATURE_META_TABLE = "DROP TABLE departure_meta;"

        val CREATE_FROM_DB = "SELECT * FROM departure_meta WHERE key = ?"
        val INSERT_DEPARTURE_META = "INSERT INTO departure_meta (key,data) VALUES(?, ?);"
        val UPDATE_DEPARTURE_META = "UPDATE departure_meta SET data = ? WHERE key = ?";
    }

    var persisted = false
        private set

    constructor(key: String, connection: Connection) : this(key, Ng.TrafficMetaData.getDefaultInstance())  {
        val statement = connection.prepareCall(CREATE_FROM_DB)
        statement.setString(1, key)
        val rs = statement.executeQuery()
        if (rs.next()) {
            data = Ng.TrafficMetaData.parseFrom(rs.getBytes("data"))
            persisted = true
        }
    }

    fun updateOrPersist(connection: Connection) {
        if (persisted) {
            updateToDb(connection)
        } else {
            persistToDb(connection)
        }
    }

    fun persistToDb(connection: Connection) {
        check(!persisted) {"Can not save to DB if already persisted!" }
        val statement = connection.prepareStatement(INSERT_DEPARTURE_META)
        statement.setString(1, key)
        statement.setBytes(2, data.toByteArray())

        if (statement.executeUpdate() != 1) {
            throw IllegalStateException("Expected 1 row to be updated.");
        }
        persisted = true
    }

    fun updateToDb(connection: Connection) {
        check(persisted) {"Can not update in DB if not persisted!" }
        val statement = connection.prepareStatement(UPDATE_DEPARTURE_META)
        statement.setBytes(1, data.toByteArray())
        statement.setString(2, key)
        if (statement.executeUpdate() != 1) {
            throw IllegalStateException("Expected 1 row to be updated.");
        }
    }

    fun markPersistedForTest() : DepartureMetaData {
        persisted = true
        return this
    }
}