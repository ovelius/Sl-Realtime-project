package db

import dagger.Component
import dagger.Module
import dagger.Provides
import org.apache.commons.dbcp2.BasicDataSource
import java.sql.Connection
import java.sql.DriverManager
import javax.inject.Provider


@Component(modules = [DbConnectionModule::class])
interface DatabaseComponent {
    fun getConnectionProvider() : Provider<Connection>
    fun getConnection() : Connection
}

@Module
class DbConnectionModule {
    private val ds = BasicDataSource()

    init
    {
        Class.forName("com.mysql.jdbc.Driver");
        ds.url = "jdbc:mysql://anka.locutus.se:3307/sl";
        ds.username = "slrealtime";
        ds.password = "keytronic";
        ds.abandonedUsageTracking = true
        ds.setMinIdle(5);
        ds.setMaxIdle(10);
        ds.maxOpenPreparedStatements = 100;
    }
    @Provides
    fun sqlConnection() : Connection {
        return ds.connection
    }
}