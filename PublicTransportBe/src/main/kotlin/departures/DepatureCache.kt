package departures

import com.google.common.base.Ticker
import com.google.common.cache.Cache
import com.google.common.cache.CacheBuilder
import java.time.Duration
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import java.util.concurrent.locks.Lock
import java.util.concurrent.locks.ReentrantLock
import java.util.function.Predicate


typealias DepartureDataLoader = (String) -> DepartureData

class DepatureCache(val loader : DepartureDataLoader,
                    val lockTimeMillis : Long,
                    ticker : Ticker,
                    cacheExpireTime : Duration) {

    private val cache : Cache<String, DepartureData> = CacheBuilder.newBuilder()
        .expireAfterWrite(cacheExpireTime)
        .ticker(ticker)
        .build()
    private val locks = ConcurrentHashMap<String, Lock>()

    fun get(key: String, expiredPredicate: Predicate<DepartureData>): DepartureData {
        var cacheData: DepartureData? = getIfValid(key, expiredPredicate)
        if (cacheData == null) {
            try {
                cacheData = lockAndLoad(key, expiredPredicate)
            } catch (e: InterruptedException) {
                throw RuntimeException(e)
            }
        }
        return cacheData
    }

    /**
     * Grab the lock for the key and try filling the cache by calling the Function.
     */
    @Throws(InterruptedException::class)
    private fun lockAndLoad(key: String,  expiredPredicate: Predicate<DepartureData>): DepartureData {
        var lock: Lock? = locks[key]
        if (lock == null) {
            lock = ReentrantLock()
            locks[key] = lock
        }
        if (!lock.tryLock(lockTimeMillis, TimeUnit.MILLISECONDS)) {
            throw InterruptedException(
                "Lock for $key not acquired within $lockTimeMillis"
            )
        }
        return try {
            // Try again in case cached was filled while waiting for lock.
            var data: DepartureData? = getIfValid(key, expiredPredicate)
            if (data == null) {
                data = loader(key)
                cache.put(key, data)
            }
            data
        } finally {
            lock.unlock()
        }
    }

    private fun getIfValid(key: String, expiredPredicate: Predicate<DepartureData>): DepartureData? {
        val data: DepartureData? = cache.getIfPresent(key)
        return if (data != null && !expiredPredicate.test(data)) {
            data
        } else null
    }
}