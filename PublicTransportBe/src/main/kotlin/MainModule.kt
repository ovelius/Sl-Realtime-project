import com.google.common.base.Ticker
import dagger.Module
import dagger.Provides

@Module
class MainModule {
    @Provides
    fun hello() : String {
        return "Hello Dagger Kotlin world :)"
    }

    @Provides
    fun hello2() : Boolean {
        return false
    }

    @Provides
    fun ticker() : Ticker {
        return Ticker.systemTicker()
    }
}