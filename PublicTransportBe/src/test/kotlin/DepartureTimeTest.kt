import com.google.common.base.Predicates
import com.google.common.base.Ticker
import departures.CacheExpiredPredicate
import departures.DepartureData
import departures.fromJsonToResRobotData
import departures.secondsUntilDeparture
import org.assertj.core.api.Assertions
import org.mockito.kotlin.mock
import java.time.Clock
import org.assertj.core.api.Assertions.assertThat
import java.time.Instant
import java.time.ZoneId
import kotlin.test.Test

class DepartureTimeTest {

    var timeInstant = Instant.now()
    var clock  = object : Clock() {
        override fun getZone(): ZoneId {
            TODO("Not yet implemented")
        }
        override fun withZone(zone: ZoneId?): Clock {
            TODO("Not implemented")
        }
        override fun instant(): Instant {
            return timeInstant
        }
    }

    fun setClockFromDepFile(file : String) : String {
        val depFile = DepartureDataTest::class.java.getResource(file)!!.readText(Charsets.UTF_8)
        val baseDep = DepartureData("123", fromJsonToResRobotData(depFile), clock).departures[0]
        // Set time to first departure time.
        timeInstant = baseDep.departureTime.toInstant()
        return depFile
    }

    @Test
    fun testSecondsUntilDeparture() {
        val depFile = setClockFromDepFile("malmo.json")
        val baseDep = DepartureData("123", fromJsonToResRobotData(depFile), clock).departures[0]

        // Set to departure time, should be 0
        timeInstant = baseDep.departureTime.toInstant()
        assertThat(secondsUntilDeparture(clock, baseDep)).isEqualTo(0)
        // Add 10 seconds.
        timeInstant = baseDep.departureTime.toInstant().plusSeconds(10)
        // Past departure is still 0 seconds.
        assertThat(secondsUntilDeparture(clock, baseDep)).isEqualTo(0)
        // Now we have 10 seconds until departure.
        timeInstant = baseDep.departureTime.toInstant().minusSeconds(10)
        assertThat(secondsUntilDeparture(clock, baseDep)).isEqualTo(10)

        // Reload the data.
        val newData = DepartureData("123", fromJsonToResRobotData(depFile), clock)
        // Just loaded.
        assertThat(newData.secondsSinceLoaded(clock)).isEqualTo(0)
        // Yet we are still 10 seconds until the first departure expires.
        assertThat(secondsUntilDeparture(clock, newData.departures[0])).isEqualTo(10)
        assertThat(secondsUntilDeparture(clock, newData.departures[1])).isEqualTo(70)
        assertThat(secondsUntilDeparture(clock, newData.departures[2])).isEqualTo(70)
        assertThat(secondsUntilDeparture(clock, newData.departures[3])).isEqualTo(70)
        assertThat(secondsUntilDeparture(clock, newData.departures[4])).isEqualTo(130)

    }

    @Test
    fun testSecondsUntilDepartureWithRealtime() {
        val depFile = setClockFromDepFile("centralen.json")
        val newData = DepartureData("123", fromJsonToResRobotData(depFile), clock)
        val dep2 = newData.departures[2]

        assertThat(dep2.isRealtime()).isTrue()
        assertThat(secondsUntilDeparture(clock, dep2)).isEqualTo(840)
    }

    @Test
    fun testDataExpiredPredicate() {
        val depFile = setClockFromDepFile("centralen.json")
        val config = ConfigProvider()

        val newData = DepartureData("123", fromJsonToResRobotData(depFile), clock)

        val predicate = CacheExpiredPredicate(config, clock, Predicates.alwaysTrue())

        // Not expired!
        assertThat(predicate.test(newData)).isFalse()
        timeInstant = timeInstant.plusSeconds(5000)
        // Now expired!
        assertThat(predicate.test(newData)).isTrue()


        timeInstant = timeInstant.minusSeconds(4990)
        assertThat(predicate.test(newData)).isTrue()

        // TODO complete test!
    }
}