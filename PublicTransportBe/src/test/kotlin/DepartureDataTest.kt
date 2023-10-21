import departures.DepartureData
import departures.fromJsonToResRobotData
import org.assertj.core.api.Assertions.assertThat
import se.locutus.proto.Ng
import java.time.Clock
import kotlin.test.Test

class DepartureDataTest {
    @Test
    fun testParseResRobotData() {
        val data = DepartureDataTest::class.java.getResource("kista.json")!!.readText(Charsets.UTF_8)
        val resRobot = fromJsonToResRobotData(data)
        val dep = DepartureData("123", resRobot, Clock.systemDefaultZone())

        assertThat(dep.departures).hasSize(23)

        val departure = dep.departures[0].toDepartureData()

        assertThat(departure).isEqualTo( Ng.DepartureData.newBuilder()
            .setCanonicalName("179 Sollentuna station")
            .setTrafficType(Ng.NgTrafficType.BUS)
            .build())
    }
}