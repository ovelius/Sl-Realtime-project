package departures

import com.google.common.base.Ticker
import com.google.common.cache.Cache
import com.google.common.cache.CacheBuilder
import com.google.common.cache.CacheLoader
import com.google.common.cache.LoadingCache
import db.OperatorConfigDb
import main.ConfigProvider
import se.locutus.proto.Ng
import se.locutus.proto.Ng.SiteId
import se.locutus.reportStat
import java.time.Duration
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import java.util.concurrent.locks.Lock
import java.util.concurrent.locks.ReentrantLock
import java.util.function.Predicate
import javax.inject.Inject


typealias DepartureDataLoader = (@JvmSuppressWildcards SiteId, @JvmSuppressWildcards Int) -> DepartureData

annotation class CacheLockTime


// How long in the future to request departures.
const val DURATION_DEFAULT = 70
const val DURATION_NO_FILTER = 720

const val CACHE_STATS_KEY = "DepartureCaching"

data class DepartureCacheResult(val data : DepartureData, val cacheHit : Boolean)

class DepartureCache @Inject constructor(val loader : DepartureDataLoader,
                                         @CacheLockTime val lockTimeMillis : Long,
                                         ticker : Ticker,
                                         val configProvider: ConfigProvider,
                                         cacheExpireTime : Duration) {

    private val cache : Cache<SiteId, DepartureData> = CacheBuilder.newBuilder()
        .expireAfterWrite(cacheExpireTime)
        .ticker(ticker)
        .build()
    private val locks : Cache<SiteId, Lock> = CacheBuilder.newBuilder()
        .expireAfterWrite(Duration.ofSeconds(30))
        .ticker(ticker)
        .build();

    fun get(key: SiteId, expiredPredicate: Predicate<DepartureData>?): DepartureCacheResult {
        var cacheData: DepartureCacheResult? = getIfValid(key, expiredPredicate)
        if (cacheData == null) {
            reportStat("departure_cache_miss", CACHE_STATS_KEY)
            try {
                cacheData = lockAndLoad(key, expiredPredicate)
            } catch (e: InterruptedException) {
                throw RuntimeException(e)
            }
        } else {
            reportStat("departure_cache_hit", CACHE_STATS_KEY)
        }
        return cacheData
    }

    /**
     * Grab the lock for the key and try filling the cache by calling the Function.
     */
    @Throws(InterruptedException::class)
    private fun lockAndLoad(key: SiteId,  expiredPredicate: Predicate<DepartureData>?): DepartureCacheResult {
        val duration = if (expiredPredicate != null)
            configProvider.readIntValueOrDefault("minutes_departure_fetch" ,DURATION_DEFAULT)
            else configProvider.readIntValueOrDefault("minutes_all_departures_fetch" ,DURATION_NO_FILTER)
        val lock: Lock = locks.get(key) {
            ReentrantLock()
        }
        if (!lock.tryLock(lockTimeMillis, TimeUnit.MILLISECONDS)) {
            throw InterruptedException(
                "Lock for $key not acquired within $lockTimeMillis"
            )
        }
        return try {
            // Try again in case cached was filled while waiting for lock.
            var data: DepartureCacheResult? = getIfValid(key, expiredPredicate)
            if (data == null) {
                data = DepartureCacheResult(loader(key, duration), false)
                cache.put(key, data.data)
            } else {
                reportStat("departure_cache_filled_waiting", CACHE_STATS_KEY)
            }
            data
        } finally {
            lock.unlock()
        }
    }

    private fun getIfValid(key: SiteId, expiredPredicate: Predicate<DepartureData>?): DepartureCacheResult? {
        val data: DepartureData? = cache.getIfPresent(key)
        return if (data != null && expiredPredicate != null &&  !expiredPredicate.test(data)) {
            DepartureCacheResult(data, true)
        } else null
    }
}