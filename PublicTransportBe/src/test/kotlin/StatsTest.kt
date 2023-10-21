import kotlin.test.Test
import org.assertj.core.api.Assertions.assertThat
import java.lang.IllegalStateException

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

    @Test
    fun testReportException() {
        val e = IllegalArgumentException("test")
        val e2 = IllegalStateException("test2")

        reportException(e)
        reportException(e)
        reportException(e2)

        assertThat(getAllExceptions()).isEqualTo(mapOf(
            "java.lang.IllegalArgumentException:StatsTest:22" to 2,
            "java.lang.IllegalStateException:StatsTest:23" to 1))
    }
}