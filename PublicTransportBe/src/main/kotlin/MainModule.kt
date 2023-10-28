import com.google.common.base.Ticker
import com.google.protobuf.util.JsonFormat
import dagger.Module
import dagger.Provides
import se.locutus.proto.Ng
import java.time.Clock
import java.time.Duration
import java.util.concurrent.atomic.AtomicReference

fun configFromResourceFile() : Ng.ServerSideConfig {
    val fileData = MainModule::class.java.getResource("config.json")!!.readText(Charsets.UTF_8)
    val newConfig = Ng.ServerSideConfig.newBuilder()
    JsonFormat.parser().merge(fileData, newConfig)
    return newConfig.build()
}
class ConfigProvider (private val config : Ng.ServerSideConfig = configFromResourceFile()) {
    fun readIntValueOrDefault(key : String, default : Int) : Int {
        val value = config.variableSettingsMap[key]
        if (value != null) {
            return value.intValue
        }
        return default
    }

    fun readStringValueOrDefault(key : String, default : String) : String {
        val value = config.variableSettingsMap[key]
        if (value != null) {
            return value.strValue
        }
        return default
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

    private var config : ConfigProvider? = null

    @Provides
    @Synchronized fun getConfig() : ConfigProvider {
        if (config == null) {
            config = ConfigProvider()
        }
        return config!!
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