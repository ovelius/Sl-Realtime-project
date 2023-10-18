import dagger.Module
import dagger.Provides
import db.StopPosition
import java.sql.Connection
import java.sql.DriverManager

@Module
class TestDbModule {

    class TestDbCreator(val connection: Connection) {
        fun createTables() {
            connection.createStatement().executeUpdate(StopPosition.CREATE_TABLE)
            connection.createStatement().executeUpdate(StopPosition.CREATE_INDEX)
            connection.createStatement().executeUpdate(StopPosition.CREATE_DEPATURE_TABLE)
        }

        fun dropTables() {
            connection.createStatement().executeUpdate(StopPosition.DROP_TABLE)
            connection.createStatement().executeUpdate(StopPosition.DROP_DEPARTURE_TABLE)
        }
    }

    @Provides
    fun getConnection() : Connection {
        Class.forName("org.hsqldb.jdbcDriver");
        val TEST_URL = "jdbc:hsqldb:mem:mymemdb"
        return DriverManager
            .getConnection(TEST_URL, "", "")
    }
}