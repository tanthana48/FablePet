package gg.tan.fablepet.residents

import gg.tan.fablepet.db.Db
import java.util.UUID

class ActiveResidentRepository {

    fun listActivePetIds(sanctuaryId: Long): Map<Int, UUID> {
        val sql = "SELECT index_slot, pet_id FROM fablepet_active_residents WHERE sanctuary_id=?"
        return Db.useConnection { c ->
            c.prepareStatement(sql).use { ps ->
                ps.setLong(1, sanctuaryId)
                ps.executeQuery().use { rs ->
                    val out = HashMap<Int, UUID>()
                    while (rs.next()) {
                        out[rs.getInt("index_slot")] = UUID.fromString(rs.getString("pet_id"))
                    }
                    out
                }
            }
        }
    }

    fun setSlot(sanctuaryId: Long, indexSlot: Int, petId: UUID): Boolean {
        val sql = """
            INSERT INTO fablepet_active_residents (sanctuary_id, index_slot, pet_id)
            VALUES (?,?,?)
            ON DUPLICATE KEY UPDATE pet_id=VALUES(pet_id)
        """.trimIndent()
        return Db.useConnection { c ->
            c.prepareStatement(sql).use { ps ->
                ps.setLong(1, sanctuaryId)
                ps.setInt(2, indexSlot)
                ps.setString(3, petId.toString())
                ps.executeUpdate() > 0
            }
        }
    }

    fun clearPet(sanctuaryId: Long, petId: UUID) {
        val sql = "DELETE FROM fablepet_active_residents WHERE sanctuary_id=? AND pet_id=?"
        Db.useConnection { c ->
            c.prepareStatement(sql).use { ps ->
                ps.setLong(1, sanctuaryId)
                ps.setString(2, petId.toString())
                ps.executeUpdate()
            }
        }
    }

    fun countActive(sanctuaryId: Long): Int {
        val sql = "SELECT COUNT(*) AS c FROM fablepet_active_residents WHERE sanctuary_id=?"
        return Db.useConnection { c ->
            c.prepareStatement(sql).use { ps ->
                ps.setLong(1, sanctuaryId)
                ps.executeQuery().use { rs ->
                    rs.next()
                    rs.getInt("c")
                }
            }
        }
    }
}
