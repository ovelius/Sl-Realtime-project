package departures

import main.ConfigProvider
import se.locutus.reportStat
import java.time.Clock
import java.util.function.Predicate


fun secondsUntilDeparture(clock : Clock, data : SingleDepartureData) : Long {
    val departureTimeSeconds = (data.realtimeDeparture ?: data.departureTime).toInstant().epochSecond
    val nowSeconds = clock.instant().epochSecond

    val secondsLeft = (departureTimeSeconds- nowSeconds)

    if (secondsLeft > 0) {
        return secondsLeft
    }
    reportStat("departure_time_passed")
    return 0
}

class CacheExpiredPredicate(
    configProvider: ConfigProvider,
    private val clock: Clock,
    private val filterPredicate : Predicate<SingleDepartureData>) : Predicate<DepartureData> {

    private val secondsAlwaysExpired = configProvider.readIntValueOrDefault("seconds_always_expired", 1200)
    private val secondsAlwaysExpiredDep = configProvider.readIntValueOrDefault("seconds_always_expired_dep", 90)
    private val secondsNeverExpired = configProvider.readIntValueOrDefault("seconds_never_expired", 5)


    override fun test(t: DepartureData): Boolean {
        val secondsSinceLoaded = t.secondsSinceLoaded(clock)
        // Very old, always refresh.
        if (secondsSinceLoaded > secondsAlwaysExpired) {
            return true
        }
        // Very fresh, always fresh!
        if (secondsSinceLoaded <= secondsNeverExpired) {
            return false
        }

        for (single in t.departures) {
            if (filterPredicate.test(single) && isExpired(single, secondsSinceLoaded)) {
                return true
            }
        }
        return false
    }

    private fun isExpired(departure :SingleDepartureData, secondsSinceLoaded : Long) : Boolean {
        val secondsUntilDeparture = secondsUntilDeparture(clock, departure)

        if (secondsUntilDeparture < secondsAlwaysExpiredDep) {
            return true
        }
        // Refresh at half the time.
        // secondsSinceLoaded counts upwards, secondsUntilDeparture counts downwards.
        // If first secondsSinceLoaded=0, secondsUntilDeparture=20. Then 10 seconds later:
        // secondsSinceLoaded=10 and secondsUntilDeparture=10 and the data is now expired.
        return secondsSinceLoaded >= secondsUntilDeparture
    }
}
