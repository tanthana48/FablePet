package gg.tan.fablepet.db

import org.bukkit.plugin.Plugin
import java.io.BufferedReader
import java.io.InputStreamReader
import java.sql.Connection

class SchemaMigrator(
    private val plugin: Plugin
) {
    data class Migration(val version: Int, val resourcePath: String)

    // Keep these in strict order. Version is our own integer.
    private val migrations = listOf(
        Migration(1, "db/migration/V1__init.sql"),
        Migration(2, "db/migration/V2__pets_stats_and_slots.sql"),
        Migration(3, "db/migration/V3__pets_ownerless_registration.sql"),
        Migration(4, "db/migration/V4__pet_energy_depleted_flag.sql"),
    )

    fun migrate() {
        Db.inTransaction { conn ->
            ensureVersionTable(conn)
            val current = getCurrentVersion(conn)
            plugin.logger.info("DB schema version: $current")

            val pending = migrations.filter { it.version > current }
            if (pending.isEmpty()) {
                plugin.logger.info("DB schema up to date. No migration necessary.")
                return@inTransaction
            }

            for (m in pending) {
                plugin.logger.info("Applying DB migration v${m.version} (${m.resourcePath})")
                val sql = readResourceText(m.resourcePath)
                executeSqlScript(conn, sql)
                setCurrentVersion(conn, m.version)
            }

            plugin.logger.info("DB migrations applied: ${pending.size} (now at v${getCurrentVersion(conn)})")
        }
    }

    private fun ensureVersionTable(conn: Connection) {
        conn.createStatement().use { st ->
            st.execute(
                """
                CREATE TABLE IF NOT EXISTS fablepet_schema_version (
                  id INT NOT NULL PRIMARY KEY,
                  version INT NOT NULL,
                  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
                ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4
                """.trimIndent()
            )
            st.execute(
                """
                INSERT INTO fablepet_schema_version (id, version)
                VALUES (1, 0)
                ON DUPLICATE KEY UPDATE version = version
                """.trimIndent()
            )
        }
    }

    private fun getCurrentVersion(conn: Connection): Int {
        conn.prepareStatement("SELECT version FROM fablepet_schema_version WHERE id=1").use { ps ->
            ps.executeQuery().use { rs ->
                rs.next()
                return rs.getInt(1)
            }
        }
    }

    private fun setCurrentVersion(conn: Connection, version: Int) {
        conn.prepareStatement("UPDATE fablepet_schema_version SET version=? WHERE id=1").use { ps ->
            ps.setInt(1, version)
            ps.executeUpdate()
        }
    }

    private fun readResourceText(path: String): String {
        val stream = plugin.getResource(path)
            ?: error("Missing migration resource in jar: $path")
        stream.use {
            BufferedReader(InputStreamReader(it, Charsets.UTF_8)).use { br ->
                return br.readText()
            }
        }
    }

    private fun executeSqlScript(conn: Connection, script: String) {
        // Very small SQL script runner:
        // - strips "--" comments
        // - splits by ';'
        // Good enough for our migration files.
        val cleaned = script.lineSequence()
            .map { line ->
                val idx = line.indexOf("--")
                if (idx >= 0) line.substring(0, idx) else line
            }
            .joinToString("\n")

        val statements = cleaned.split(';')
            .map { it.trim() }
            .filter { it.isNotBlank() }

        conn.createStatement().use { st ->
            for (sql in statements) {
                st.execute(sql)
            }
        }
    }
}
