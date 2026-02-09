package gg.tan.fablepet.db

import com.zaxxer.hikari.HikariDataSource
import java.sql.Connection

object Db {
    private var ds: HikariDataSource? = null

    fun init(dataSource: HikariDataSource) {
        ds = dataSource
    }

    fun connection(): Connection {
        return requireNotNull(ds) { "Db not initialized" }.connection
    }

    inline fun <T> useConnection(block: (Connection) -> T): T {
        connection().use { c -> return block(c) }
    }

    inline fun <T> inTransaction(block: (Connection) -> T): T {
        connection().use { c ->
            val oldAutoCommit = c.autoCommit
            c.autoCommit = false
            try {
                val result = block(c)
                c.commit()
                return result
            } catch (t: Throwable) {
                runCatching { c.rollback() }
                throw t
            } finally {
                c.autoCommit = oldAutoCommit
            }
        }
    }
}
