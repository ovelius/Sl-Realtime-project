import dagger.Component
import dagger.Module
import dagger.Provides
import db.DatabaseComponent
import db.StopPosition
import se.locutus.proto.Ng
import java.sql.Connection
import org.assertj.core.api.Assertions.assertThat
import java.sql.DriverManager
import kotlin.test.*

class StopPositionTest {
    val stopId1 = "site1"
    lateinit var db : TestDb

    @Component(modules = [TestStringHolderModule::class])
    interface TestDb : DatabaseComponent {
    }

    @Module
    internal class TestStringHolderModule {
        @Provides
        fun getConnection() : Connection {
            Class.forName("org.hsqldb.jdbcDriver");
            val TEST_URL = "jdbc:hsqldb:mem:mymemdb"
            return DriverManager
                .getConnection(TEST_URL, "", "")
        }
    }

    @BeforeTest
    fun createTable() {
        db = DaggerStopPositionTest_TestDb.create()
        db.getConnection().createStatement().executeUpdate(StopPosition.CREATE_TABLE)
        db.getConnection().createStatement().executeUpdate(StopPosition.CREATE_INDEX)
        db.getConnection().createStatement().executeUpdate(StopPosition.CREATE_DEPATURE_TABLE)
    }

    @AfterTest
    fun dropTable() {
        db.getConnection().createStatement().executeUpdate(StopPosition.DROP_TABLE)
        db.getConnection().createStatement().executeUpdate(StopPosition.DROP_DEPARTURE_TABLE)
    }

    @Test
    fun testStopPositionPersistance() {
        val stop = StopPosition(
            stopId1, "stop", 1.0, 2.0)
        assert(!stop.persisted) { "Shouldn't be persisted!" }

        stop.persistToDb(db.getConnection())

        val stop2 = StopPosition(stopId1, db.getConnection())
        assert(stop2.persisted) { "Should be persisted!" }

        assertAllPropertiesEqual(stop, stop2)
    }

    @Test
    fun testStopPositionUpdates() {
        val stop = StopPosition(
            stopId1, "stop", 1.0, 2.0)
        stop.persistToDb(db.getConnection())

        stop.name = "banana"
        stop.lng = 2.3
        stop.lat = 4.2

        stop.updateToDb(db.getConnection())

        val stop2 = StopPosition(stopId1, db.getConnection())
        assertAllPropertiesEqual(stop, stop2)
    }

    private fun assertAllPropertiesEqual(stop : StopPosition, stop2 : StopPosition) {
        assertEquals(stop, stop2)
        assertEquals(stop.name, stop2.name)
        assertEquals(stop.lat, stop2.lat)
        assertEquals(stop.lng, stop2.lng)
    }


    @Test
    fun testAddTrafficTypes() {
        val stop = StopPosition(
            stopId1, "stop", 1.0, 2.0
        )
        assertThat(stop.hasTrafficType(Ng.NgTrafficType.TRAM)).isFalse()
        assertThat(stop.hasTrafficType(Ng.NgTrafficType.METRO)).isFalse()
        assertThat(stop.hasTrafficType(Ng.NgTrafficType.BUS)).isFalse()
        assertThat(stop.hasTrafficType(Ng.NgTrafficType.BOAT)).isFalse()
        assertThat(stop.hasTrafficType(Ng.NgTrafficType.TRAIN)).isFalse()

        stop.addTrafficType(Ng.NgTrafficType.BOAT)

        assertThat(stop.hasTrafficType(Ng.NgTrafficType.BOAT)).isTrue()
        assertThat(stop.hasTrafficType(Ng.NgTrafficType.TRAM)).isFalse()
        assertThat(stop.hasTrafficType(Ng.NgTrafficType.METRO)).isFalse()
        assertThat(stop.hasTrafficType(Ng.NgTrafficType.BUS)).isFalse()
        assertThat(stop.hasTrafficType(Ng.NgTrafficType.TRAIN)).isFalse()

        stop.addTrafficType(Ng.NgTrafficType.METRO)
        stop.addTrafficType(Ng.NgTrafficType.TRAIN)
        stop.addTrafficType(Ng.NgTrafficType.TRAM)
        stop.addTrafficType(Ng.NgTrafficType.BUS)

        assertThat(stop.hasTrafficType(Ng.NgTrafficType.TRAM)).isTrue()
        assertThat(stop.hasTrafficType(Ng.NgTrafficType.METRO)).isTrue()
        assertThat(stop.hasTrafficType(Ng.NgTrafficType.BUS)).isTrue()
        assertThat(stop.hasTrafficType(Ng.NgTrafficType.BOAT)).isTrue()
        assertThat(stop.hasTrafficType(Ng.NgTrafficType.TRAIN)).isTrue()
    }
}