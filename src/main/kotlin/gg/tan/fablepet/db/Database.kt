package gg.tan.fablepet.db

import com.zaxxer.hikari.HikariConfig
import com.zaxxer.hikari.HikariDataSource
import gg.tan.fablepet.config.ConfigService
import org.bukkit.plugin.java.JavaPlugin
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

class Database(
    private val plugin: JavaPlugin,
    private val configService: ConfigService
) {
    private var dataSource: HikariDataSource? = null

    val executor: ExecutorService = Executors.newFixedThreadPool(4) { r ->
        Thread(r, "FablePet-DB").apply { isDaemon = true }
    }

    fun start() {
        val cfg = readConfig()
        val hikari = HikariConfig().apply {
            jdbcUrl = cfg.jdbcUrl
            username = cfg.username
            password = cfg.password
            maximumPoolSize = cfg.maximumPoolSize
            minimumIdle = cfg.minimumIdle
            connectionTimeout = cfg.connectionTimeoutMs
            leakDetectionThreshold = cfg.leakDetectionMs
            poolName = "FablePet-Hikari"
        }

        val ds = HikariDataSource(hikari)
        dataSource = ds
        Db.init(ds)

        // No Flyway. Just run our schema migrator.
        SchemaMigrator(plugin).migrate()
    }

    fun stop() {
        runCatching { executor.shutdown() }
        runCatching { dataSource?.close() }
        dataSource = null
    }

    private fun readConfig(): DatabaseConfig {
        val yml = configService.configYml
        return DatabaseConfig(
            jdbcUrl = yml.getString("database.jdbc_url")!!.trim(),
            username = yml.getString("database.username")!!.trim(),
            password = yml.getString("database.password").orEmpty(),
            maximumPoolSize = yml.getInt("database.pool.maximum_pool_size", 10),
            minimumIdle = yml.getInt("database.pool.minimum_idle", 2),
            connectionTimeoutMs = yml.getLong("database.pool.connection_timeout_ms", 10_000L),
            leakDetectionMs = yml.getLong("database.pool.leak_detection_ms", 0L)
        )
    }
}
