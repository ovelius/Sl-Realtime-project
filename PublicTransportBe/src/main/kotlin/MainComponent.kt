import dagger.Component
import db.DbConnectionModule
import java.sql.Connection
import javax.inject.Singleton

@Component( modules = [MainModule::class, DbConnectionModule::class])
interface MainComponent {
    fun getConnection() : Connection

    fun getMainHandler() : MainHandler
}