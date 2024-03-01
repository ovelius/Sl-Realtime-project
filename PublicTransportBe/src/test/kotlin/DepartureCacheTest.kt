import com.google.common.base.Predicates
import com.google.common.base.Ticker
import departures.*
import main.ConfigProvider
import org.mockito.kotlin.mock
import java.time.Clock

import org.assertj.core.api.Assertions.assertThat
import se.locutus.proto.Ng.SiteId
import java.time.Duration
import java.util.concurrent.locks.ReentrantLock
import kotlin.test.Test

class DepartureCacheTest {
    var data : DepartureData? = null

    var ticker : Ticker = mock<Ticker> {
        fun read() : Long {
            return 1L
        }
    }

    var loaderCalls = 0
    var sleepLoading = 0L
    private val lock = ReentrantLock()

    val fakeLoader : DepartureDataLoader = { siteId: @JvmSuppressWildcards SiteId, i: @JvmSuppressWildcards Int ->
        loaderCalls++
        if (sleepLoading > 0L) {
            Thread.sleep(sleepLoading)
        }
        data!!
    }
    val cache = DepartureCache(fakeLoader, 10000, ticker, ConfigProvider(), Duration.ofMillis(2000))

    fun sid(str: String) :SiteId {
        return SiteId.newBuilder().setStrSiteId(str).build()
    }

    @Test
    fun testCacheLoading() {
        val file = DepartureDataTest::class.java.getResource("kista.json")!!.readText(Charsets.UTF_8)
        val resRobot = fromJsonToResRobotData(file)
        data = DepartureData("123", resRobot, Clock.systemDefaultZone()) { _, _, it-> it}

        val got = cache.get(sid("123"), Predicates.alwaysTrue())

        assertThat(got).isEqualTo(DepartureCacheResult(data!!, false))
        assertThat(loaderCalls).isEqualTo(1)
        cache.get(sid("123"), Predicates.alwaysTrue())
        assertThat(loaderCalls).isEqualTo(2)

        // Never expired.
        cache.get(sid("123"), Predicates.alwaysFalse())
        assertThat(loaderCalls).isEqualTo(2)
    }

    @Test
    fun testCacheLoadingTwoThreads() {
        val file = DepartureDataTest::class.java.getResource("kista.json")!!.readText(Charsets.UTF_8)
        val resRobot = fromJsonToResRobotData(file)
        data = DepartureData("123", resRobot, Clock.systemDefaultZone()) { _, _, it-> it}

        sleepLoading = 2000L

        for (i in 0..10) {
            Thread {
                val got = cache.get(sid("123"), Predicates.alwaysFalse())
                println("Thread $i finished")
                assertThat(got).isEqualTo(DepartureCacheResult(data!!, true))
            }.start()
        }

        val got = cache.get(sid("123"), Predicates.alwaysFalse())
        assertThat(got).isEqualTo(DepartureCacheResult(data!!, true))
        // Only loaded data once.
        assertThat(loaderCalls).isEqualTo(1)
    }
}