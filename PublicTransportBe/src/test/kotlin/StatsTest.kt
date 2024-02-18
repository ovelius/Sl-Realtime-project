import kotlin.test.Test
import org.assertj.core.api.Assertions.assertThat
import se.locutus.*
import java.lang.IllegalStateException
import java.time.Duration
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

        assertThat(getAllExceptions()).hasSize(2)
    }

    @Test
    fun testHourlyStats() {
        val fakeClock = TestDbModule.FakeClock()
        val h = HourlyStatsCollector(fakeClock, 3)
        val startInstant = fakeClock.timeInstant
        val startInstantPlusHour = fakeClock.timeInstant.plus(Duration.ofHours(1))
        val startInstantPlusTwoHour = fakeClock.timeInstant.plus(Duration.ofHours(2))
        val startInstantPlusThreeHour = fakeClock.timeInstant.plus(Duration.ofHours(3))

        h.logRequest()
        h.logRequest()
        h.logRequest()

        assertThat(h.getHourlySamples()).isEqualTo(listOf(HourRequestSample(startInstant, 3)))

        // Still same hour.
        fakeClock.timeInstant = fakeClock.timeInstant.plus(Duration.ofMinutes(59))
        h.logRequest()
        assertThat(h.getHourlySamples()).isEqualTo(listOf(HourRequestSample(startInstant, 4)))

        fakeClock.timeInstant = fakeClock.timeInstant.plus(Duration.ofMinutes(2))
        h.logRequest()
        // Started new hour.
        assertThat(h.getHourlySamples()).isEqualTo(listOf(
            HourRequestSample(startInstantPlusHour, 1),
            HourRequestSample(startInstant, 4)))

        h.logRequest()
        assertThat(h.getHourlySamples()).isEqualTo(listOf(
            HourRequestSample(startInstantPlusHour, 2),
            HourRequestSample(startInstant, 4)))

        // One more hour.
        fakeClock.timeInstant = fakeClock.timeInstant.plus(Duration.ofMinutes(61))
        h.logRequest()
        assertThat(h.getHourlySamples()).isEqualTo(listOf(
            HourRequestSample(startInstantPlusTwoHour, 1),
            HourRequestSample(startInstantPlusHour, 2),
            HourRequestSample(startInstant, 4)))

        // Now window ends.
        fakeClock.timeInstant = fakeClock.timeInstant.plus(Duration.ofMinutes(61))
        h.logRequest()
        h.logRequest()

        // Removed oldest data.
        assertThat(h.getHourlySamples()).isEqualTo(listOf(
            HourRequestSample(startInstantPlusThreeHour, 2),
            HourRequestSample(startInstantPlusTwoHour, 1),
            HourRequestSample(startInstantPlusHour, 2)))
    }
}