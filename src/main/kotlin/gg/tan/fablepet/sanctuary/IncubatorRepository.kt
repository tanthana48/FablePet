package gg.tan.fablepet.sanctuary

import gg.tan.fablepet.db.Db
import org.bukkit.plugin.Plugin

class IncubatorRepository(private val plugin: Plugin) {

    fun ensureRowExists(sanctuaryId: Long) {
        val sql = """
            INSERT INTO fablepet_incubators (sanctuary_id, state)
            VALUES (?, 'EMPTY')
            ON DUPLICATE KEY UPDATE updated_at = CURRENT_TIMESTAMP
        """.trimIndent()

        Db.useConnection { c ->
            c.prepareStatement(sql).use { ps ->
                ps.setLong(1, sanctuaryId)
                ps.executeUpdate()
            }
        }
    }
}
