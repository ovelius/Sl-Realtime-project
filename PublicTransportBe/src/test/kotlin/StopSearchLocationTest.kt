import departures.createStopPositionFromResRobotData
import departures.fromJsonToResRobotStopData
import org.assertj.core.api.Assertions.assertThat
import se.locutus.proto.Ng.NgTrafficType
import kotlin.test.Test

class StopSearchLocationTest {

    @Test
    fun testParseResRobotStopData() {
        val data = DepartureDataTest::class.java.getResource("stop_search.json")!!.readText(Charsets.UTF_8)
        val resRoboData = fromJsonToResRobotStopData(data)

        assertThat(resRoboData.stopLocationOrCoordLocation).hasSize(10)

        val stopLocation = checkNotNull(resRoboData.stopLocationOrCoordLocation[0].StopLocation)
        val position = createStopPositionFromResRobotData(stopLocation)

        assertThat(position.name).isEqualTo(stopLocation.name)
        assertThat(position.sid).isEqualTo(stopLocation.extId)

        for (type in listOf(NgTrafficType.TRAM, NgTrafficType.BUS, NgTrafficType.TRAIN)) {
            assertThat(position.hasTrafficType(type)).`as`("Has traffic type $type"). isTrue()
        }
    }

    @Test
    fun testParseResRobotStopDataWithMetro() {
        val data = DepartureDataTest::class.java.getResource("stop_search_metro.json")!!.readText(Charsets.UTF_8)
        val resRoboData = fromJsonToResRobotStopData(data)

        val stopLocation = checkNotNull(resRoboData.stopLocationOrCoordLocation[0].StopLocation)
        val position = createStopPositionFromResRobotData(stopLocation)

        for (type in listOf(NgTrafficType.BUS, NgTrafficType.METRO)) {
            assertThat(position.hasTrafficType(type)).`as`("Has traffic type $type"). isTrue()
        }
    }


    @Test
    fun testParseResRobotStopDataWithStrangeName() {
        val data = DepartureDataTest::class.java.getResource("stop_jenny.json")!!.readText(Charsets.UTF_8)
        val resRoboData = fromJsonToResRobotStopData(data)

        var withStopLocation = 0
        for (stop in resRoboData.stopLocationOrCoordLocation) {
            if (stop.StopLocation != null) {
                withStopLocation ++
            }
        }

        assertThat(withStopLocation).isEqualTo(3)
    }

    @Test
    fun testParseResRobotMetaStop() {
        val data = DepartureDataTest::class.java.getResource("stop_search_meta.json")!!.readText(Charsets.UTF_8)
        val resRoboData = fromJsonToResRobotStopData(data)

        val stopData = resRoboData.stopLocationOrCoordLocation[0]

        assertThat(stopData.StopLocation?.name).isEqualTo("SOLNA CENTRUM")
        assertThat(stopData.StopLocation?.meta).isTrue()

        val stopPosition = createStopPositionFromResRobotData(stopData.StopLocation!!)

        assertThat(stopPosition.listAllTrafficTypes()).isEqualTo(setOf(NgTrafficType.METRO, NgTrafficType.TRAM, NgTrafficType.BUS))
        assertThat(stopPosition.isMetaStop()).isTrue()
    }
}