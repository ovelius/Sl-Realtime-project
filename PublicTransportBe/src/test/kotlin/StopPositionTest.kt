import dagger.Component
import db.DatabaseComponent
import db.StopPosition
import db.queryByDepartureName
import db.queryByLocationBox
import se.locutus.proto.Ng
import org.assertj.core.api.Assertions.assertThat
import se.locutus.proto.Ng.DepartureData
import se.locutus.proto.Ng.SiteId
import se.locutus.proto.Ng.StopData
import se.locutus.proto.StopDataKt
import kotlin.test.*

class StopPositionTest {
    val stopId1 = "site1"
    val stopId2 = "site2"
    val stopId3 = "site3"

    lateinit var db : TestDb
    lateinit var testDb : TestDbModule.TestDbCreator

    @Component(modules = [TestDbModule::class])
    interface TestDb : DatabaseComponent {
    }

    @BeforeTest
    fun createTable() {
        db = DaggerStopPositionTest_TestDb.create()
        testDb = TestDbModule.TestDbCreator(db.getConnection())
        testDb.createTables()
    }

    @AfterTest
    fun dropTable() {
        testDb.dropTables()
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
    fun testStopPositionSameInformation() {
        val stop = StopPosition(
            stopId1, "stop", 1.0, 2.0
        )
        val stop2 = StopPosition(
            stopId1, "stop", 2.0, 2.0
        )
        stop2.addTrafficType(Ng.NgTrafficType.TRAIN)

        assertThat(stop.maybeUpdateWithInfoFrom(stop2)).isTrue()
        // It got updated, false now.
        assertThat(stop.maybeUpdateWithInfoFrom(stop2)).isFalse()
    }

    @Test
    fun testToStopData() {
        val stop = StopPosition(
            stopId1, "stop(banana)", 3.0, 5.0
        )
        val stop2 = StopPosition(
            stopId1, "stop2", 2.0, 2.0
        )

        assertThat(stop.toStopData()).isEqualTo(
            StopData.newBuilder()
                .setLat(3.0)
                .setLng(5.0)
                .setCanonicalName("stop(banana)")
                .setDisplayName("stop")
                .setSite(SiteId.newBuilder().setStrSiteId(stopId1))
                .build())
        assertThat(stop2.toStopData()).isEqualTo(
            StopData.newBuilder()
                .setLat(2.0)
                .setLng(2.0)
                .setCanonicalName("stop2")
                .setSite(SiteId.newBuilder().setStrSiteId(stopId1))
                .setDisplayName("stop2")
                .build())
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

    @Test
    fun testQueryAllStopsWithDeparture() {
        val stop1 = StopPosition(
                stopId1, "stop", 1.0, 2.0
        ).persistToDb(db.getConnection())
        val stop2 = StopPosition(
            stopId2, "stop2", 1.0, 2.0
        ).persistToDb(db.getConnection())

        assertThat(stop1.maybeUpdateDepartures(db.getConnection(), listOf(newDeparture("123 Kista").build())))
            .isEqualTo(1)
        assertThat(stop2.maybeUpdateDepartures(db.getConnection(), listOf(newDeparture("123 Kista").build())))
            .isEqualTo(1)

        val stops = queryByDepartureName(db.getConnection(), "123 Kista")
        assertThat(stops).hasSize(2)
        assertThat(stops[0].sid).isEqualTo(stopId1)
        assertThat(stops[1].sid).isEqualTo(stopId2)
    }

    @Test
    fun testStoreDepartures() {
        val stop = StopPosition(
            stopId1, "stop", 1.0, 2.0
        )

        stop.persistToDb(db.getConnection())

        assertThat(stop.maybeUpdateDepartures(db.getConnection(), listOf(newDeparture("123 Kista").build())))
            .isEqualTo(1)

        // Not stored again.
        var oneDeparture = newDeparture("123 Kista").build()
        assertThat(stop.maybeUpdateDepartures(db.getConnection(), listOf(oneDeparture)))
            .isEqualTo(0)
        // Modify it.
        oneDeparture = oneDeparture.toBuilder().setColor(33).build()
        // Now updated.
        assertThat(stop.maybeUpdateDepartures(db.getConnection(), listOf(oneDeparture)))
            .isEqualTo(1)

        // Two new items.
        assertThat(stop.maybeUpdateDepartures(db.getConnection(), listOf(newDeparture("123 Akalla").build(),
                newDeparture("1234 BBB").build())))
            .isEqualTo(2)

        val stop2 = StopPosition(
            stopId1, "stop", 1.0, 2.0
        )

        assertThat(stop2.getAllDepartures(db.getConnection())).isEqualTo(mapOf(
            "123 Kista" to newDeparture("123 Kista").setColor(33).build(),
            "123 Akalla" to newDeparture("123 Akalla").build(),
            "1234 BBB" to newDeparture("1234 BBB").build()
        ))
        // Is cached.
        assertThat(stop2.inMemoryDepartures).isEqualTo(mapOf(
            "123 Kista" to newDeparture("123 Kista").setColor(33).build(),
            "123 Akalla" to newDeparture("123 Akalla").build(),
            "1234 BBB" to newDeparture("1234 BBB").build()
        ))
    }


    @Test
    fun testQueryByLocation() {
        val stop1 = StopPosition(stopId1, "stop1", 5.0, 5.0)
        stop1.persistToDb(db.getConnection())
        val stop2 = StopPosition(stopId2, "stop2", 5.0, 10.0)
        stop2.persistToDb(db.getConnection())
        val stop3 = StopPosition(stopId3, "stop3", 10.0, 10.0)
        stop3.persistToDb(db.getConnection())

        assertThat(queryByLocationBox(db.getConnection(), 3.0, 11.0, 3.0, 11.0)).hasSize(3)
        assertThat(queryByLocationBox(db.getConnection(), 3.0, 11.0, 8.0, 11.0)).containsExactly(
            StopPosition(stopId3, "stop3", 10.0, 10.0)
        )
        assertThat(queryByLocationBox(db.getConnection(), 3.0, 6.0, 4.0, 6.0)).containsExactly(
            StopPosition(stopId1, "stop1", 10.0, 10.0)
        )
        assertThat(queryByLocationBox(db.getConnection(), 8.0, 11.0, 10.2, 11.0)).hasSize(0)
    }
}