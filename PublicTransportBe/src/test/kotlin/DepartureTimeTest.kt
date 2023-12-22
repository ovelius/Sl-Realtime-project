import com.google.common.base.Predicate
import com.google.common.base.Predicates
import departures.*
import main.ConfigProvider
import org.assertj.core.api.Assertions.assertThat
import kotlin.test.Test

class DepartureTimeTest {

    private var clock  = TestDbModule.FakeClock()
    private val nameReplace : DepartureNameReplacer = { _, _,it : String ->
        it
    }

    @Test
    fun testSecondsUntilDeparture() {
        val depFile = setLoadFileAndSetClockFromIt("malmo.json", clock)
        val baseDep = DepartureData("123", fromJsonToResRobotData(depFile), clock, nameReplace).departures[0]

        // Set to departure time, should be 0
        clock.timeInstant = baseDep.departureTime.toInstant()
        assertThat(secondsUntilDeparture(clock, baseDep)).isEqualTo(0)
        // Add 10 seconds.
        clock.timeInstant = baseDep.departureTime.toInstant().plusSeconds(10)
        // Past departure is still 0 seconds.
        assertThat(secondsUntilDeparture(clock, baseDep)).isEqualTo(0)
        // Now we have 10 seconds until departure.
        clock.timeInstant = baseDep.departureTime.toInstant().minusSeconds(10)
        assertThat(secondsUntilDeparture(clock, baseDep)).isEqualTo(10)

        // Reload the data.
        val newData = DepartureData("123", fromJsonToResRobotData(depFile), clock, nameReplace)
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
        val depFile = setLoadFileAndSetClockFromIt("centralen.json", clock)
        val newData = DepartureData("123", fromJsonToResRobotData(depFile), clock, nameReplace)
        val dep2 = newData.departures[2]

        assertThat(dep2.isRealtime()).isTrue()
        assertThat(secondsUntilDeparture(clock, dep2)).isEqualTo(840)
    }

    @Test
    fun testDataExpiredPredicate() {
        val depFile = setLoadFileAndSetClockFromIt("centralen.json", clock)
        val config = ConfigProvider()

        val newData = DepartureData("123", fromJsonToResRobotData(depFile), clock, nameReplace)

        val predicate = CacheExpiredPredicate(config, clock, Predicates.alwaysTrue())

        // Not expired!
        assertThat(predicate.test(newData)).isFalse()
        clock.timeInstant = clock.timeInstant.plusSeconds(5000)
        // Now expired!
        assertThat(predicate.test(newData)).isTrue()
        // Back to 10 seconds having passed.
        clock.timeInstant = clock.timeInstant.minusSeconds(4990)


        var filterForDeparture = "40 Södertälje centrum station"
        // 40 Södertälje centrum station for filter, seconds left: 50 =)
        val filterPredicate = Predicate<SingleDepartureData> { input ->
            println("Looking at '${input?.getCanonicalName()}' for '$filterForDeparture' filter, seconds left: ${secondsUntilDeparture(clock, input)} =)")
            // input.trafficType != Ng.NgTrafficType.METRO
            input?.getCanonicalName().equals(filterForDeparture)
        }
        val predicate2 = CacheExpiredPredicate(config, clock, filterPredicate)
        // 50 seconds will always be considered expired.
        assertThat(predicate2.test(newData)).isTrue()


        // Looking at 7 Stockholm Waldemarsudde for filter, seconds left: 410 =)
        filterForDeparture = "7 Stockholm Waldemarsudde"
        // This filter hasn't expired yet.
        assertThat(predicate2.test(newData)).isFalse()

        clock.timeInstant = clock.timeInstant.plusSeconds(180)
        // Still not expired.
        assertThat(predicate2.test(newData)).isFalse()
        // Now enough time has passed.
        clock.timeInstant = clock.timeInstant.plusSeconds(100)
        // It has expired.
        assertThat(predicate2.test(newData)).isTrue()
    }
}