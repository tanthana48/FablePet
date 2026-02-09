package gg.tan.fablepet.incubator

import gg.tan.fablepet.db.Db
import org.bukkit.plugin.Plugin
import java.time.Instant
import java.util.UUID

class IncubatorRepository(private val plugin: Plugin) {

    fun getBySanctuaryId(sanctuaryId: Long): IncubatorRecord? {
        val sql = "SELECT * FROM fablepet_incubators WHERE sanctuary_id = ? LIMIT 1"
        return Db.useConnection { c ->
            c.prepareStatement(sql).use { ps ->
                ps.setLong(1, sanctuaryId)
                ps.executeQuery().use { rs ->
                    if (!rs.next()) return@useConnection null
                    map(rs)
                }
            }
        }
    }

    fun setWaitConfirm(sanctuaryId: Long, eggKey: String) {
        val sql = """
            UPDATE fablepet_incubators
            SET state='WAIT_CONFIRM', egg_key=?, start_time=NULL, end_time=NULL, egg_entity_uuid=NULL, egg_mythic_id_used=NULL
            WHERE sanctuary_id=?
        """.trimIndent()
        Db.useConnection { c ->
            c.prepareStatement(sql).use { ps ->
                ps.setString(1, eggKey)
                ps.setLong(2, sanctuaryId)
                ps.executeUpdate()
            }
        }
    }

    fun setIncubating(
        sanctuaryId: Long,
        eggKey: String,
        start: Instant,
        end: Instant,
        eggEntityUuid: UUID,
        mythicIdUsed: String
    ) {
        val sql = """
            UPDATE fablepet_incubators
            SET state='INCUBATING', egg_key=?, start_time=?, end_time=?, egg_entity_uuid=?, egg_mythic_id_used=?
            WHERE sanctuary_id=?
        """.trimIndent()
        Db.useConnection { c ->
            c.prepareStatement(sql).use { ps ->
                ps.setString(1, eggKey)
                ps.setTimestamp(2, java.sql.Timestamp.from(start))
                ps.setTimestamp(3, java.sql.Timestamp.from(end))
                ps.setString(4, eggEntityUuid.toString())
                ps.setString(5, mythicIdUsed)
                ps.setLong(6, sanctuaryId)
                ps.executeUpdate()
            }
        }
    }

    fun setReady(sanctuaryId: Long) {
        val sql = "UPDATE fablepet_incubators SET state='READY' WHERE sanctuary_id=?"
        Db.useConnection { c ->
            c.prepareStatement(sql).use { ps ->
                ps.setLong(1, sanctuaryId)
                ps.executeUpdate()
            }
        }
    }

    fun clearToEmpty(sanctuaryId: Long) {
        val sql = """
            UPDATE fablepet_incubators
            SET state='EMPTY', egg_key=NULL, start_time=NULL, end_time=NULL, egg_entity_uuid=NULL, egg_mythic_id_used=NULL
            WHERE sanctuary_id=?
        """.trimIndent()
        Db.useConnection { c ->
            c.prepareStatement(sql).use { ps ->
                ps.setLong(1, sanctuaryId)
                ps.executeUpdate()
            }
        }
    }

    private fun map(rs: java.sql.ResultSet): IncubatorRecord {
        val start = rs.getTimestamp("start_time")?.toInstant()
        val end = rs.getTimestamp("end_time")?.toInstant()
        val eggUuid = rs.getString("egg_entity_uuid")?.let(UUID::fromString)
        val updated = rs.getTimestamp("updated_at").toInstant()

        return IncubatorRecord(
            sanctuaryId = rs.getLong("sanctuary_id"),
            state = IncubatorState.fromDb(rs.getString("state")),
            eggKey = rs.getString("egg_key"),
            startTime = start,
            endTime = end,
            eggEntityUuid = eggUuid,
            eggMythicIdUsed = rs.getString("egg_mythic_id_used"),
            updatedAt = updated
        )
    }
}
