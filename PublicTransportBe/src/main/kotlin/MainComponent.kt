import dagger.Component
import db.DbConnectionModule
import departures.DeparturesModule
import net.HttpClientModule
import net.HttpLoader
import java.sql.Connection
import java.time.Clock
import javax.inject.Provider
import javax.inject.Singleton

@Component( modules = [MainModule::class, TimeModule::class, DbConnectionModule::class, HttpClientModule::class, DeparturesModule::class])
interface MainComponent {
    fun getConnectionProvider() : Provider<Connection>

    fun getMainHandler() : MainHandler

    fun getClock(): Clock
}