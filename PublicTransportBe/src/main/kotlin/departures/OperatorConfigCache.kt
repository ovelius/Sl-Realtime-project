package departures

import main.ConfigProvider
import com.google.common.base.Function
import com.google.common.cache.CacheBuilder
import com.google.common.cache.CacheLoader
import com.google.common.cache.LoadingCache
import db.OperatorConfigDb
import se.locutus.proto.Ng
import java.sql.Connection
import java.time.Duration
import javax.inject.Inject
import javax.inject.Provider
import javax.inject.Singleton

@Singleton
class OperatorConfigCache @Inject constructor(val connectionProvider : Provider<Connection>,
                                              private val configProvider: ConfigProvider
)
    : Function <Ng.ResRobotOperatorEnum, OperatorConfigDb> {

    val operatorConfigCache : LoadingCache<Ng.ResRobotOperatorEnum, OperatorConfigDb> = CacheBuilder.newBuilder()
        .expireAfterAccess(
            Duration.ofHours(configProvider.readIntValueOrDefault("operator_config_cache_expire_hours",12)
            .toLong()))
        .build(
            object : CacheLoader<Ng.ResRobotOperatorEnum, OperatorConfigDb>() {
                override fun load(key: Ng.ResRobotOperatorEnum): OperatorConfigDb {
                    return withConnection {
                        OperatorConfigDb(key, it)
                    }
                }
            });

    override fun apply(input: Ng.ResRobotOperatorEnum): OperatorConfigDb {
        return operatorConfigCache.get(input)
    }

    fun refreshConfig(operatorConfigDb: OperatorConfigDb, data : Ng.OperatorConfig) {
        operatorConfigDb.data = data
        withConnection {
            operatorConfigDb.updateOrPersist(it)
            operatorConfigCache.put(operatorConfigDb.key, operatorConfigDb)
        }
    }

    fun<T> withConnection(op : (connect : Connection) -> T) : T {
        connectionProvider.get().use { it ->
            return op(it)
        }
    }
}