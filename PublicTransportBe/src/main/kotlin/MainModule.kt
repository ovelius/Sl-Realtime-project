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
}