import kotlin.test.Test
import org.assertj.core.api.Assertions.assertThat
import se.locutus.*
import java.lang.IllegalStateException
import kotlin.test.BeforeTest

class StatsTest {

    @BeforeTest
    fun reset() {
        resetAll()
    }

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

        assertThat(partitionStatsByClass())
            .isEqualTo(mapOf(
                "StatsTest" to mapOf("my_event" to 2, "my_event2" to 1, "my_event3" to 3)))
    }

    @Test
    fun testReportException() {
        val e = IllegalArgumentException("test")
        val e2 = IllegalStateException("test2")

        reportException(e)
        reportException(e)
        reportException(e2)

        assertThat(getAllExceptions()).isEqualTo(mapOf(
            "java.lang.IllegalArgumentException:StatsTest:${e.stackTrace[0].lineNumber}" to 2,
            "java.lang.IllegalStateException:StatsTest:${e2.stackTrace[0].lineNumber}" to 1))

        assertThat(getExceptionSamples()["java.lang.IllegalStateException:StatsTest:${e2.stackTrace[0].lineNumber}"]).isEqualTo(e2)
    }
}