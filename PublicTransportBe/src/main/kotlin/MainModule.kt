import com.google.common.base.Ticker
import dagger.Binds
import dagger.Module
import dagger.Provides
import departures.DepartureDataLoader
import departures.DepartureDataLoaderImpl
import java.time.Duration


@Module
class MainModule {
    @Provides
    fun ticker() : Ticker {
        return Ticker.systemTicker()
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