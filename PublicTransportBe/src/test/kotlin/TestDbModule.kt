import com.google.common.base.Ticker
import com.google.common.collect.Maps
import dagger.Module
import dagger.Provides
import db.OperatorConfigDb
import db.StopPosition
import departures.DepartureData
import departures.fromJsonToResRobotData
import departures.sanitizeDirection
import net.HttpBytesLoader
import net.HttpLoader
import org.apache.http.pool.PoolStats
import se.locutus.proto.Ng
import java.sql.Connection
import java.sql.DriverManager
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import javax.inject.Inject


fun setLoadFileAndSetClockFromIt(file : String, clock : TestDbModule.FakeClock) : String {
    val depFile = DepartureDataTest::class.java.getResource(file)!!.readText(Charsets.UTF_8)
    val baseDep = DepartureData("123", fromJsonToResRobotData(depFile), clock
    ) { _, _, it: String ->
        sanitizeDirection(it)
    }.departures[0]
    // Set time to first departure time.
    clock.timeInstant = baseDep.departureTime.toInstant()
    return depFile
}

fun newDeparture(name : String) : Ng.DepartureData.Builder {
    return Ng.DepartureData.newBuilder()
        .setCanonicalName(name)
        .setColor(123)
        .setGroupOfLineId(23)
        .setTrafficType(Ng.NgTrafficType.METRO)
        .setDirectionId(2)
}

@Module
class TestDbModule {

    val fakeHttpLoader = FakeHttpLoader()
    class FakeHttpLoader() {
        val responses = Maps.newHashMap<String, String>()
        val responsesBytes = Maps.newHashMap<String, ByteArray>()
        val requests = Maps.newHashMap<String, Int>()

        private fun logRequest(key : String) {
            if (!requests.containsKey(key)) {
                requests[key] = 0
            }
            requests[key] = requests[key]!! + 1
        }

        val httpGet: HttpLoader = {
            val key = it.toString()
            logRequest(key)

            check(responses.containsKey(key)) {
                "Missing faked response for $key, do have: ${responses.keys}"
            }
            val response = responses[key]!!
            responses.remove(key)
            response
        }

        val httpBytesGet: HttpBytesLoader = {
            val key = it.toString()
            logRequest(key)

            check(responsesBytes.containsKey(key)) {
                "Missing faked response for $key, does have: ${responses.keys}"
            }
            val response = responsesBytes[key]!!
            responsesBytes.remove(key)
            response
        }

        fun putFakeResponse(url : String, data : String) {
            responses[url] = data
        }

        fun putFakeResponse(url : String, data : ByteArray) {
            responsesBytes[url] = data
        }

        fun reset() {
            requests.clear()
            responses.clear()
            responsesBytes.clear()
        }
    }

    class TestDbCreator @Inject constructor(val connection: Connection) {
        fun createTables() {
            connection.createStatement().executeUpdate(StopPosition.CREATE_TABLE)
            connection.createStatement().executeUpdate(StopPosition.TRY_CREATE_INDEX)
            connection.createStatement().executeUpdate(StopPosition.CREATE_DEPATURE_TABLE)
            connection.createStatement().executeUpdate(OperatorConfigDb.CREATE_OPERATOR_CONFIG_TABLE)
        }

        fun dropTables() {
            connection.createStatement().executeUpdate(StopPosition.DROP_TABLE)
            connection.createStatement().executeUpdate(StopPosition.DROP_DEPARTURE_TABLE)
            connection.createStatement().executeUpdate(OperatorConfigDb.DROP_OPERATOR_CONFIG_TABLE)
        }
    }


    class FakeClock @Inject constructor(): Clock() {
        var timeInstant = Instant.now()
        override fun getZone(): ZoneId {
            TODO("Not yet implemented")
        }

        override fun withZone(zone: ZoneId?): Clock {
            TODO("Not yet implemented")
        }

        override fun instant(): Instant {
            return timeInstant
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
    fun getHttpBytesLoader() : HttpBytesLoader {
        return fakeHttpLoader.httpBytesGet
    }

    @Provides
    fun getFakeLoader() : FakeHttpLoader {
        return fakeHttpLoader
    }


    val singleFakeClock = FakeClock()
    @Provides
    fun getClock() : Clock {
        return singleFakeClock
    }

    @Provides
    fun getFakeClock() : FakeClock {
        return singleFakeClock
    }

    @Provides
    fun getTicker() : Ticker {
        return Ticker.systemTicker()
    }

    @Provides
    fun getPoolStats() : PoolStats {
        return PoolStats(1,1,1,1)
    }
}