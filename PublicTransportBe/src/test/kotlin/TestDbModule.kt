import com.google.common.collect.Maps
import dagger.Module
import dagger.Provides
import db.DepartureMetaData
import db.StopPosition
import net.HttpLoader
import org.apache.http.HttpResponse
import org.apache.http.client.methods.HttpGet
import org.apache.http.impl.client.HttpClients
import org.apache.http.util.EntityUtils
import java.sql.Connection
import java.sql.DriverManager
import javax.inject.Inject

@Module
class TestDbModule {

    val fakeHttpLoader = FakeHttpLoader()
    class FakeHttpLoader() {
        val responses = Maps.newHashMap<String, String>()
        val requests = Maps.newHashMap<String, Int>()

        val httpGet: HttpLoader = {
            val key = it.toString()
            if (!requests.containsKey(key)) {
                requests[key] = 0
            }
            requests[key] = requests[key]!! + 1

            check(responses.containsKey(key)) {
                "Missing faked response for $key"
            }
            val response = responses[key]!!
            responses.remove(key)

            response
        }

        fun putFakeResponse(url : String, data : String) {
            responses[url] = data
        }

        fun reset() {
            requests.clear()
            responses.clear()
        }
    }

    class TestDbCreator @Inject constructor(val connection: Connection) {
        fun createTables() {
            connection.createStatement().executeUpdate(StopPosition.CREATE_TABLE)
            connection.createStatement().executeUpdate(StopPosition.CREATE_INDEX)
            connection.createStatement().executeUpdate(StopPosition.CREATE_DEPATURE_TABLE)
            connection.createStatement().executeUpdate(DepartureMetaData.CREATE_DEPATURE_META_TABLE)
        }

        fun dropTables() {
            connection.createStatement().executeUpdate(StopPosition.DROP_TABLE)
            connection.createStatement().executeUpdate(StopPosition.DROP_DEPARTURE_TABLE)
            connection.createStatement().executeUpdate(DepartureMetaData.DROP_DEPATURE_META_TABLE)
        }
    }

    @Provides
    fun getConnection() : Connection {
        Class.forName("org.hsqldb.jdbcDriver");
        val TEST_URL = "jdbc:hsqldb:mem:mymemdb"
        return DriverManager
            .getConnection(TEST_URL, "", "")
    }

    @Provides
    fun getHttpLoader() : HttpLoader {
        return fakeHttpLoader.httpGet
    }

    @Provides
    fun getFakeLoader() : FakeHttpLoader {
        return fakeHttpLoader
    }
}