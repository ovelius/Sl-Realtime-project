import dagger.Binds
import dagger.Component
import db.DbConnectionModule
import departures.DeparturesModule
import net.HttpClientModule
import net.HttpLoader
import org.apache.http.pool.PoolStats
import java.sql.Connection
import java.time.Clock
import javax.inject.Provider
import javax.inject.Singleton


@Singleton
@Component( modules = [MainModule::class, TimeModule::class, DbConnectionModule::class, HttpClientModule::class, DeparturesModule::class, HandlerModule::class])
interface MainComponent {
    fun getConnectionProvider() : Provider<Connection>

    fun getMainHandler() : MainHandler

    fun getClock(): Clock

    fun getPoolStats() : PoolStats

    fun getHttpLoader(): HttpLoader
}