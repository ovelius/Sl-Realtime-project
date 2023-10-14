import departures.DepartureData
import departures.fromJsonToResRobotData
import org.assertj.core.api.Assertions.assertThat
import java.time.Clock
import kotlin.test.Test

class DepartureDataTest {
    @Test
    fun testParseResRobotData() {
        val data = DepartureDataTest::class.java.getResource("kista.json")!!.readText(Charsets.UTF_8)

        val resRobot = fromJsonToResRobotData(data)

        val dep = DepartureData("123", resRobot, Clock.systemDefaultZone())

        assertThat(dep.departures).hasSize(234)
    }
}