package db

import dagger.Component
import dagger.Module
import dagger.Provides
import java.sql.Connection
import java.sql.DriverManager

@Component(modules = [DbConnectionModule::class])
interface DatabaseComponent {
    fun getConnection() : Connection
}

@Module
class DbConnectionModule {
    @Provides
    fun sqlConnection() : Connection {
        // Fake to avoid connecting to real db..
        val jdbcUrl = "jdbc:mysql://anka2.locutus.se:3307/sl"
        return DriverManager
            .getConnection(jdbcUrl, "slrealtime", "keytronic")
    }
}