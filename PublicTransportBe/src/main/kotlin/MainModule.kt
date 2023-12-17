import com.google.common.base.Ticker
import com.google.common.cache.CacheBuilder
import com.google.common.cache.CacheLoader
import com.google.common.cache.LoadingCache
import com.google.protobuf.util.JsonFormat
import dagger.Binds
import dagger.Module
import dagger.Provides
import db.OperatorConfigDb
import org.apache.lucene.util.SloppyMath
import se.locutus.proto.Ng
import se.locutus.proto.Ng.OperatorConfig
import se.locutus.proto.Ng.ResRobotOperatorEnum
import se.locutus.reportStat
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

class ConfigProvider (private var config : Ng.ServerSideConfig = configFromResourceFile()) {

    fun reload() {
        config = configFromResourceFile()
    }

    fun operatorIconUrl(operator: Ng.ResRobotOperatorEnum) : String? {
        return config.operatorIconUrlsMap[operator.toString()]
    }

    fun colorFromConfig(operator: Ng.ResRobotOperatorEnum, key : String) : Int? {
        val configKey = "${operator}_$key"
        return config.hardcodedColorMappingsMap[configKey]
    }

    fun readIntValueOrDefault(key : String, default : Int) : Int {
        val value = config.variableSettingsMap[key]
        if (value != null) {
            return value.intValue
        }
        reportStat("missing_int_key_${key}_default_${default}")
        return default
    }

    fun readStringValueOrDefault(key : String, default : String) : String {
        val value = config.variableSettingsMap[key]
        if (value != null) {
            return value.strValue
        }
        reportStat("missing_str_key_${key}_default_${default}")
        return default
    }

    fun legacyMapping(sid : Long) : String? {
        return config.legacyStopMappingMap[sid]
    }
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
    private var config : ConfigProvider = ConfigProvider()

    @Provides
    fun getConfig() : ConfigProvider {
        return config
    }

    @Provides
    fun cacheWaitTimeMs() : Long {
        return 5000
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