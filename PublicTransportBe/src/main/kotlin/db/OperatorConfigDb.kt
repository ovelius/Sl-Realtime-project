package db

import departures.fallBackMetaDataKey
import se.locutus.proto.Ng
import se.locutus.proto.Ng.OperatorConfig
import se.locutus.proto.Ng.ResRobotOperatorEnum
import java.sql.Connection

fun addPlaceHolderMetaData(data : Ng.OperatorConfig) : OperatorConfig {
    val builder = data.toBuilder()
    for (type in Ng.NgTrafficType.entries) {
        if (type == Ng.NgTrafficType.UNRECOGNIZED) continue
        val key = fallBackMetaDataKey(type)
        if (!builder.containsDepartureMetadata(key)) {
            builder.putDepartureMetadata(key, Ng.TrafficMetaData.newBuilder().setColor(0).build())
        }
    }
    return builder.build()
}

class OperatorConfigDb(val key : Ng.ResRobotOperatorEnum, var data : Ng.OperatorConfig) {

    companion object {
        val CREATE_OPERATOR_CONFIG_TABLE = """CREATE TABLE IF NOT EXISTS operator_config
            (operator_key VARCHAR(200) NOT NULL,
            PRIMARY KEY(operator_key),
            data_blob VARBINARY (10000) NOT NULL)"""
        val DROP_OPERATOR_CONFIG_TABLE = "DROP TABLE operator_config;"

        val CREATE_FROM_DB = "SELECT * FROM operator_config WHERE operator_key = ?"
        val ALL_FROM_DB = "SELECT * FROM operator_config"
        val INSERT_OPERATOR_CONFIG = "INSERT INTO operator_config (operator_key,data_blob) VALUES(?, ?);"
        val UPDATE_OPERATOR_CONFIG = "UPDATE operator_config SET data_blob = ? WHERE operator_key = ?";

        fun listAllFromDb(connection: Connection) = buildList<OperatorConfigDb> {
            val statement = connection.prepareCall(ALL_FROM_DB)
            val rs = statement.executeQuery()
            while (rs.next()) {
                val config = Ng.OperatorConfig.parseFrom(rs.getBytes("data_blob"))
                add(OperatorConfigDb(config.operator, config))
            }
        }
    }

    var persisted = false
        private set

    constructor(key: Ng.ResRobotOperatorEnum, connection: Connection) : this(key, Ng.OperatorConfig.newBuilder().setOperator(key).build())  {
        val statement = connection.prepareCall(CREATE_FROM_DB)
        statement.setString(1, key.toString())
        val rs = statement.executeQuery()
        if (rs.next()) {
            data = Ng.OperatorConfig.parseFrom(rs.getBytes("data_blob"))
            check(key == data.operator) { "Data ${data.operator} must equal key $key! "}
            persisted = true
        }
    }

    private val writeLock = Any()

    fun updateOrPersist(connection: Connection) {
        val expected = data
        synchronized(writeLock) {
            if (expected != data) {
                throw IllegalStateException("Data doesn't, match. Race?")
            }
            check(key == data.operator) { "Can't persist: Data ${data.operator} must equal key $key! "}
            if (persisted) {
                updateToDb(connection)
            } else {
                persistToDb(connection)
            }
        }
    }

    private fun persistToDb(connection: Connection) {
        check(!persisted) {"Can not save to DB if already persisted!" }
        val statement = connection.prepareStatement(INSERT_OPERATOR_CONFIG)
        statement.setString(1, key.toString())
        statement.setBytes(2, data.toByteArray())

        if (statement.executeUpdate() != 1) {
            throw IllegalStateException("Expected 1 row to be updated.");
        }
        persisted = true
    }

    private fun updateToDb(connection: Connection) {
        check(persisted) {"Can not update in DB if not persisted!" }
        val statement = connection.prepareStatement(UPDATE_OPERATOR_CONFIG)
        statement.setBytes(1, data.toByteArray())
        statement.setString(2, key.toString())
        if (statement.executeUpdate() != 1) {
            throw IllegalStateException("Expected 1 row to be updated.");
        }
    }

    fun markPersistedForTest() : OperatorConfigDb {
        persisted = true
        return this
    }
}