package gg.tan.fablepet.sanctuary

import gg.tan.fablepet.db.Db
import org.bukkit.plugin.Plugin
import java.sql.Statement
import java.time.Instant
import java.util.UUID

class SanctuaryRepository(private val plugin: Plugin) {

    fun findActiveByOwner(owner: UUID): SanctuaryRecord? {
        val sql = """
            SELECT * FROM fablepet_sanctuaries
            WHERE owner_uuid = ? AND removed_at IS NULL
            ORDER BY sanctuary_id DESC
            LIMIT 1
        """.trimIndent()

        return Db.useConnection { c ->
            c.prepareStatement(sql).use { ps ->
                ps.setString(1, owner.toString())
                ps.executeQuery().use { rs ->
                    if (!rs.next()) return@useConnection null
                    map(rs)
                }
            }
        }
    }

    fun findById(sanctuaryId: Long): SanctuaryRecord? {
        val sql = "SELECT * FROM fablepet_sanctuaries WHERE sanctuary_id = ? LIMIT 1"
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

    fun listAllActive(): List<SanctuaryRecord> {
        val sql = "SELECT * FROM fablepet_sanctuaries WHERE removed_at IS NULL"
        return Db.useConnection { c ->
            c.prepareStatement(sql).use { ps ->
                ps.executeQuery().use { rs ->
                    val out = ArrayList<SanctuaryRecord>()
                    while (rs.next()) out.add(map(rs))
                    out
                }
            }
        }
    }

    fun insert(
        owner: UUID,
        world: String,
        x: Double,
        y: Double,
        z: Double,
        yaw: Float,
        pitch: Float,
        level: Int,
        entityUuid: UUID?
    ): Long {
        val sql = """
            INSERT INTO fablepet_sanctuaries
            (owner_uuid, world, x, y, z, yaw, pitch, level, entity_uuid)
            VALUES (?,?,?,?,?,?,?,?,?)
        """.trimIndent()

        return Db.useConnection { c ->
            c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS).use { ps ->
                ps.setString(1, owner.toString())
                ps.setString(2, world)
                ps.setDouble(3, x)
                ps.setDouble(4, y)
                ps.setDouble(5, z)
                ps.setFloat(6, yaw)
                ps.setFloat(7, pitch)
                ps.setInt(8, level)
                ps.setString(9, entityUuid?.toString())
                ps.executeUpdate()
                ps.generatedKeys.use { keys ->
                    if (!keys.next()) error("Failed to fetch generated sanctuary_id")
                    keys.getLong(1)
                }
            }
        }
    }

    fun updateEntityUuid(sanctuaryId: Long, entityUuid: UUID?) {
        val sql = "UPDATE fablepet_sanctuaries SET entity_uuid=? WHERE sanctuary_id=?"
        Db.useConnection { c ->
            c.prepareStatement(sql).use { ps ->
                ps.setString(1, entityUuid?.toString())
                ps.setLong(2, sanctuaryId)
                ps.executeUpdate()
            }
        }
    }

    fun softRemove(sanctuaryId: Long): Int {
        val sql = "UPDATE fablepet_sanctuaries SET removed_at = CURRENT_TIMESTAMP WHERE sanctuary_id=? AND removed_at IS NULL"
        return Db.useConnection { c ->
            c.prepareStatement(sql).use { ps ->
                ps.setLong(1, sanctuaryId)
                ps.executeUpdate()
            }
        }
    }

    private fun map(rs: java.sql.ResultSet): SanctuaryRecord {
        fun ts(name: String): Instant = rs.getTimestamp(name).toInstant()
        val removedTs = rs.getTimestamp("removed_at")?.toInstant()

        return SanctuaryRecord(
            sanctuaryId = rs.getLong("sanctuary_id"),
            owner = UUID.fromString(rs.getString("owner_uuid")),
            world = rs.getString("world"),
            x = rs.getDouble("x"),
            y = rs.getDouble("y"),
            z = rs.getDouble("z"),
            yaw = rs.getFloat("yaw"),
            pitch = rs.getFloat("pitch"),
            level = rs.getInt("level"),
            entityUuid = rs.getString("entity_uuid")?.let(UUID::fromString),
            removedAt = removedTs,
            createdAt = ts("created_at"),
            updatedAt = ts("updated_at")
        )
    }
}
