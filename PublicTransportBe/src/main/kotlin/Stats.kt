import com.google.common.collect.Maps
import java.lang.StackWalker.*
import java.util.concurrent.atomic.AtomicInteger

private fun functionNameWithStackWalker(): String? {
    return getInstance().walk { frames ->
        frames.filter { it.className != "StatsKt" }
            .findFirst().map { it.className }.orElse(null)
    }
}

val stats = Maps.newConcurrentMap<String, Int>()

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

fun getAllStats() : Map<String, Int> {
    return stats.toMap()
}
