import kotlin.test.Test
import org.assertj.core.api.Assertions.assertThat

class StatsTest {

    @Test
    fun testStats() {
        reportStat("my_event")
        reportStat("my_event")
        reportStat("my_event2")
        reportStat("my_event3", 3)

        assertThat(getAllStats()).isEqualTo(mapOf(
            "StatsTest/my_event" to 2,
            "StatsTest/my_event2" to 1,
            "StatsTest/my_event3" to 3))
    }
}