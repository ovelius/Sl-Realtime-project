package se.locutus

import com.google.common.collect.Maps
import se.locutus.proto.Ng
import java.lang.Exception
import java.lang.StackWalker.*
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.temporal.TemporalAmount
import java.time.temporal.TemporalUnit
import java.util.concurrent.ConcurrentMap
import java.util.concurrent.atomic.AtomicInteger
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.max
import kotlin.math.min

const val DELIMITER = "/"
const val REQUEST_SAMPLE_WINDOW = 30

private fun functionNameWithStackWalker(): String? {
    return getInstance().walk { frames ->
        frames.filter { !it.className.endsWith("StatsKt") }
            .findFirst().map { it.className }.orElse(null)
    }
}

data class HourRequestSample(val startHour : Instant, var requests : Int, var latencyMs : Int,
                             var minMs : Int = Int.MAX_VALUE, var maxMs : Int = 0) {
}

@Singleton
class HourlyStatsCollector(val clock : Clock, private val hoursToKeep : Int = 24) {
    private var periodInstant = clock.instant()
    private var collectedSamples = mutableListOf(HourRequestSample(periodInstant, 0, 0))

    fun logRequest(latencyMs : Int) {
       val now = clock.instant()
       if (now.isAfter(periodInstant.plus(Duration.ofHours(1)))) {
           synchronized(collectedSamples) {
               periodInstant = periodInstant.plus(Duration.ofHours(1))
               collectedSamples[0].latencyMs /= collectedSamples[0].requests
               collectedSamples.add(0, HourRequestSample(periodInstant, 0, 0))

               while (collectedSamples.size > hoursToKeep) {
                   collectedSamples.removeLast()
               }
           }
       }
       collectedSamples[0].requests++
       collectedSamples[0].latencyMs += latencyMs
       val nowMin = collectedSamples[0].minMs
       val nowMax = collectedSamples[0].maxMs
       collectedSamples[0].minMs = min(nowMin, latencyMs)
       collectedSamples[0].maxMs = max(nowMax, latencyMs)
    }

    fun getHourlySamples() : List<HourRequestSample> {
        synchronized(collectedSamples) {
            return collectedSamples.toList()
        }
    }
}

val stats: ConcurrentMap<String, Int> = Maps.newConcurrentMap<String, Int>()
val exceptions: ConcurrentMap<String, Int> = Maps.newConcurrentMap<String, Int>()
val clientVersionMap: ConcurrentMap<Int, Int> = Maps.newConcurrentMap<Int, Int>()
val exceptionSamples: ConcurrentMap<String, Exception> = Maps.newConcurrentMap<String, Exception>()

val requestSuccessFul = AtomicInteger(0)
val requestErrors = AtomicInteger(0)

fun reportRequest(failed : Boolean) {
    val errors = if (failed) requestErrors.incrementAndGet() else  requestErrors.get()
    val success = if (failed) requestSuccessFul.get() else  requestSuccessFul.incrementAndGet()

    if (errors + success > REQUEST_SAMPLE_WINDOW) {
        requestErrors.set(if (failed) 1 else 0)
        requestSuccessFul.set(if (failed) 0 else 1)
    }
}

fun reportRequestVersion(header : Ng.RequestHeader) {
    val api = header.api
    if (!clientVersionMap.containsKey(api)) {
        clientVersionMap[api] = 0
    }
    clientVersionMap[api] = clientVersionMap[api]!! + 1
}

fun sampleRequestFailureRate() : Double {
    val errors = requestErrors.get()
    val success = requestSuccessFul.get()
    return errors.toDouble() / (errors + success).coerceAtLeast(1)
}

fun requestWindowSize() : Int {
  return requestErrors.get() + requestSuccessFul.get()
}

fun reportStat(key : String,  classKey : String? = null) {
    reportStat(key, 1, classKey)
}

fun reportStat(key : String, count : Int, classKey : String? = null) {
    val klass = classKey ?: functionNameWithStackWalker()
    val fullKey = "$klass${DELIMITER}$key"
    if (!stats.containsKey(fullKey)) {
        stats[fullKey] = count
    } else {
        stats[fullKey] = stats[fullKey]!! + count
    }
}

fun reportException(exception: Exception) {
    val trace0 = exception.stackTrace[0]
    val line1 = "${exception.javaClass.canonicalName}:${trace0.className}:${trace0.lineNumber}"

    if (!exceptions.containsKey(line1)) {
        exceptions[line1] = 0
    }
    exceptions[line1] = exceptions[line1]!! + 1
    exceptionSamples[line1] = exception
}

fun getAllStats() : Map<String, Int> {
    return stats.toMap()
}

fun partitionStatsByClass() : Map<String, Map<String, Int>> {
    val stats = getAllStats()
    val partitioned = mutableMapOf<String, MutableMap<String, Int>>()

    for (key in stats.keys) {
        val split = key.split(DELIMITER)
        val classKey = split[0]
        val statsKey = split[1]

        if (!partitioned.containsKey(classKey)) {
            partitioned[classKey] = mutableMapOf()
        }
        partitioned[classKey]!![statsKey] = stats[key]!!
    }
    return partitioned
}

fun getAllExceptions() : Map<String, Int> {
    return exceptions.toMap()
}

fun getExceptionSamplesAsString() = buildMap<String, String> {
    for (key in exceptionSamples.keys) {
        var stack : String = exceptionSamples[key]!!.toString()
        for (frame in exceptionSamples[key]!!.stackTrace) {
            stack += frame
        }
        put(key, stack)
    }
}

fun resetAll() {
    exceptions.clear()
    exceptionSamples.clear()
    stats.clear()
}
