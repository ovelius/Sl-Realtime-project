import com.google.common.base.Ticker
import com.google.protobuf.util.JsonFormat
import dagger.Binds
import dagger.Module
import dagger.Provides
import org.apache.lucene.util.SloppyMath
import se.locutus.proto.Ng
import java.time.Clock
import java.time.Duration

fun configFromResourceFile() : Ng.ServerSideConfig {
    val fileData = MainModule::class.java.getResource("config.json")!!.readText(Charsets.UTF_8)
    val newConfig = Ng.ServerSideConfig.newBuilder()
    JsonFormat.parser().merge(fileData, newConfig)
    return newConfig.build()
}

fun calculateDistanceInMeters(
    lat1: Double, long1: Double, lat2: Double,
    long2: Double
): Double {
    return SloppyMath.haversinMeters(lat1, long1, lat2, long2)
}


@Module
class TimeModule {
    @Provides
    fun ticker() : Ticker {
        return Ticker.systemTicker()
    }

    @Provides
    fun clock() : Clock {
        return Clock.systemUTC()
    }

}

@Module
class MainModule {
    @Provides
    fun cacheWaitTimeMs() : Long {
        return 5000
    }

    @Provides
    fun hourStatsHours() : Int {
        return 24
    }

    @Provides
    fun cacheExpireDuration() : Duration {
        return Duration.ofHours(1)
    }
}

@Module
abstract class HandlerModule {
    @Binds
    abstract fun bindHandler(handler: MainHandler): RequestHandlerFunction

}