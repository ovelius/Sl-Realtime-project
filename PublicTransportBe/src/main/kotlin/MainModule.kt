import com.google.common.base.Ticker
import com.google.protobuf.util.JsonFormat
import dagger.Binds
import dagger.Module
import dagger.Provides
import org.apache.lucene.util.SloppyMath
import se.locutus.HourlyStatsCollector
import se.locutus.proto.Ng
import se.locutus.reportStat
import java.io.File
import java.time.Clock
import java.time.Duration
import javax.inject.Singleton

private val configFileName = "${System.getProperty("user.home")}/public_transport_config.json"
const val CONFIG_RESOURCE = "config.json"

fun configFromResourceFile() : Ng.ServerSideConfig {
    val fileData = readConfigFileData()
    val file = File(configFileName)
    if (!file.exists()) {
        reportStat("Reading config resource, rewriting to $configFileName :)")
        file.writeText(fileData)
    }
    return configFromData(fileData)
}

fun configFromData(data : String) : Ng.ServerSideConfig {
    val newConfig = Ng.ServerSideConfig.newBuilder()
    JsonFormat.parser().merge(data, newConfig)
    return newConfig.build()
}

fun readConfigFileData() : String {
    val file = File(configFileName)
    val resource = MainModule::class.java.getResource(CONFIG_RESOURCE)!!
    var fileData = resource.readText(Charsets.UTF_8)
    if (file.exists()) {
        reportStat("Reading config from file $configFileName")
        fileData = file.readText(Charsets.UTF_8)
    }
    return fileData
}

fun writeConfigReturnNew(jsonConfig : String) : Ng.ServerSideConfig {
    // Parse the json first before storing it.
    val parsed = configFromData(jsonConfig)
    val file = File(configFileName)
    file.writeText(jsonConfig)
    return parsed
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