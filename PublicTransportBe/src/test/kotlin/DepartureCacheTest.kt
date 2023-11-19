import com.google.common.base.Predicates
import com.google.common.base.Ticker
import departures.DepartureData
import departures.DepartureDataLoader
import departures.DepartureCache
import departures.fromJsonToResRobotData
import org.mockito.kotlin.mock
import java.time.Clock

import org.assertj.core.api.Assertions.assertThat
import se.locutus.proto.Ng.SiteId
import java.time.Duration
import kotlin.test.Test

class DepartureCacheTest {
    var data : DepartureData? = null

    var ticker : Ticker = mock<Ticker> {
        fun read() : Long {
            return 1L
        }
    }

    var loaderCalls = 0
    val fakeLoader : DepartureDataLoader = { siteId: @JvmSuppressWildcards SiteId, i: @JvmSuppressWildcards Int ->
        loaderCalls++
        data!!
    }
    val cache = DepartureCache(fakeLoader, 500, ticker, Duration.ofMillis(500))

    fun sid(str: String) :SiteId {
        return SiteId.newBuilder().setStrSiteId(str).build()
    }

    @Test
    fun testCacheLoading() {
        val file = DepartureDataTest::class.java.getResource("kista.json")!!.readText(Charsets.UTF_8)
        val resRobot = fromJsonToResRobotData(file)
        data = DepartureData("123", resRobot, Clock.systemDefaultZone())

        val got = cache.get(sid("123"), Predicates.alwaysTrue())

        assertThat(got).isEqualTo(data)
        assertThat(loaderCalls).isEqualTo(1)
        cache.get(sid("123"), Predicates.alwaysTrue())
        assertThat(loaderCalls).isEqualTo(2)

        // Never expired.
        cache.get(sid("123"), Predicates.alwaysFalse())
        assertThat(loaderCalls).isEqualTo(2)
    }
}