import dagger.Component
import db.DbConnectionModule
import departures.DeparturesModule
import net.HttpClientModule
import net.HttpLoader
import java.sql.Connection
import javax.inject.Singleton

@Component( modules = [MainModule::class, DbConnectionModule::class, HttpClientModule::class, DeparturesModule::class])
interface MainComponent {
    fun getConnection() : Connection

    fun getMainHandler() : MainHandler
}