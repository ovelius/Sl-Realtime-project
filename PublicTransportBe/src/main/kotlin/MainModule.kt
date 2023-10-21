import com.google.common.base.Ticker
import dagger.Module
import dagger.Provides

@Module
class MainModule {
    @Provides
    fun ticker() : Ticker {
        return Ticker.systemTicker()
    }
}