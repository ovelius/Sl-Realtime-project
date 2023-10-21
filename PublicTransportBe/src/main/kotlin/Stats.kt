package se.locutus

import com.google.common.collect.Maps
import java.lang.Exception
import java.lang.StackWalker.*
import java.util.concurrent.ConcurrentMap
import java.util.concurrent.atomic.AtomicInteger

private fun functionNameWithStackWalker(): String? {
    return getInstance().walk { frames ->
        frames.filter { !it.className.endsWith("StatsKt") }
            .findFirst().map { it.className }.orElse(null)
    }
}

val stats: ConcurrentMap<String, Int> = Maps.newConcurrentMap<String, Int>()
val exceptions: ConcurrentMap<String, Int> = Maps.newConcurrentMap<String, Int>()
val exceptionSamples: ConcurrentMap<String, Exception> = Maps.newConcurrentMap<String, Exception>()

fun reportStat(key : String) {
    reportStat(key, 1)
}
fun reportStat(key : String, count : Int) {
    val klass = functionNameWithStackWalker()
    val fullKey = "$klass/$key"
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

fun getAllExceptions() : Map<String, Int> {
    return exceptions.toMap()
}

fun resetAll() {
    exceptions.clear()
    stats.clear()
}
