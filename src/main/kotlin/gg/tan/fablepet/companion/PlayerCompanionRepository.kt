package gg.tan.fablepet.companion

import gg.tan.fablepet.db.Db
import java.util.UUID

class PlayerCompanionRepository {

    fun get(owner: UUID): UUID? {
        val sql = "SELECT pet_id FROM fablepet_player_companion WHERE owner_uuid=? LIMIT 1"
        return Db.useConnection { c ->
            c.prepareStatement(sql).use { ps ->
                ps.setString(1, owner.toString())
                ps.executeQuery().use { rs ->
                    if (!rs.next()) return@useConnection null
                    UUID.fromString(rs.getString("pet_id"))
                }
            }
        }
    }

    fun set(owner: UUID, petId: UUID) {
        val sql = """
            INSERT INTO fablepet_player_companion (owner_uuid, pet_id)
            VALUES (?, ?)
            ON DUPLICATE KEY UPDATE pet_id=VALUES(pet_id), updated_at=CURRENT_TIMESTAMP
        """.trimIndent()
        Db.useConnection { c ->
            c.prepareStatement(sql).use { ps ->
                ps.setString(1, owner.toString())
                ps.setString(2, petId.toString())
                ps.executeUpdate()
            }
        }
    }

    fun clear(owner: UUID) {
        val sql = "DELETE FROM fablepet_player_companion WHERE owner_uuid=?"
        Db.useConnection { c ->
            c.prepareStatement(sql).use { ps ->
                ps.setString(1, owner.toString())
                ps.executeUpdate()
            }
        }
    }
}
