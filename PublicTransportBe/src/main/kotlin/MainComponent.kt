import dagger.Component
import javax.inject.Singleton

@Singleton
@Component( modules = [MainModule::class])
interface MainComponent {
    fun getHello() : String
    fun getHello2() : Boolean
}