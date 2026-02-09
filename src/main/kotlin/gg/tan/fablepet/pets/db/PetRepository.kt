package gg.tan.fablepet.pets.db

import gg.tan.fablepet.db.Db
import gg.tan.fablepet.pets.PetMode
import gg.tan.fablepet.pets.PetStatus
import gg.tan.fablepet.pets.model.PetRecord
import java.time.Instant
import java.util.UUID

class PetRepository {

    fun insertOwnerlessUnregistered(
        petId: UUID,
        speciesId: String,
        star: Int,
        personalityId: String,
        utilityMountable: Boolean,
        utilityPickup: Boolean,
        skillSlots: Int,
        level: Int,
        exp: Long,
        hunger: Int,
        dirt: Int,
        mood: String,
        energy: Int,
        statsJson: String?
    ) {
        val sql = """
            INSERT INTO fablepet_pets
            (pet_id, owner_uuid, registered, sanctuary_id, species_id, star, personality_id,
             utility_mountable, utility_pickup, skill_slots, level, exp, status, mode,
             hunger, dirt, mood, energy, energy_depleted, last_decay_at, stats_json)
            VALUES
            (?, NULL, FALSE, NULL, ?, ?, ?,
             ?, ?, ?, ?, ?, 'ALIVE', 'RESIDENT_INACTIVE',
             ?, ?, ?, ?, FALSE, NULL, ?)
        """.trimIndent()

        Db.useConnection { c ->
            c.prepareStatement(sql).use { ps ->
                ps.setString(1, petId.toString())
                ps.setString(2, speciesId)
                ps.setInt(3, star)
                ps.setString(4, personalityId)
                ps.setBoolean(5, utilityMountable)
                ps.setBoolean(6, utilityPickup)
                ps.setInt(7, skillSlots)
                ps.setInt(8, level)
                ps.setLong(9, exp)
                ps.setInt(10, hunger)
                ps.setInt(11, dirt)
                ps.setString(12, mood)
                ps.setInt(13, energy)
                ps.setString(14, statsJson)
                ps.executeUpdate()
            }
        }
    }

    fun registerToOwner(petId: UUID, owner: UUID, sanctuaryId: Long): Boolean {
        val sql = """
            UPDATE fablepet_pets
            SET owner_uuid=?, registered=TRUE, sanctuary_id=?
            WHERE pet_id=? AND owner_uuid IS NULL AND registered=FALSE
        """.trimIndent()

        return Db.useConnection { c ->
            c.prepareStatement(sql).use { ps ->
                ps.setString(1, owner.toString())
                ps.setLong(2, sanctuaryId)
                ps.setString(3, petId.toString())
                ps.executeUpdate() > 0
            }
        }
    }

    fun unregisterToOwnerless(petId: UUID, expectedOwner: UUID): Boolean {
        val sql = """
            UPDATE fablepet_pets
            SET owner_uuid=NULL, registered=FALSE, sanctuary_id=NULL, mode='RESIDENT_INACTIVE'
            WHERE pet_id=? AND owner_uuid=? AND registered=TRUE
        """.trimIndent()

        return Db.useConnection { c ->
            c.prepareStatement(sql).use { ps ->
                ps.setString(1, petId.toString())
                ps.setString(2, expectedOwner.toString())
                ps.executeUpdate() > 0
            }
        }
    }

    fun setMode(petId: UUID, owner: UUID, newMode: PetMode): Boolean {
        val sql = """
            UPDATE fablepet_pets
            SET mode=?
            WHERE pet_id=? AND owner_uuid=? AND registered=TRUE AND status='ALIVE'
        """.trimIndent()

        return Db.useConnection { c ->
            c.prepareStatement(sql).use { ps ->
                ps.setString(1, newMode.name)
                ps.setString(2, petId.toString())
                ps.setString(3, owner.toString())
                ps.executeUpdate() > 0
            }
        }
    }

    fun updateEnergyAndDepleted(petId: UUID, energy: Int, depleted: Boolean) {
        val sql = "UPDATE fablepet_pets SET energy=?, energy_depleted=? WHERE pet_id=?"
        Db.useConnection { c ->
            c.prepareStatement(sql).use { ps ->
                ps.setInt(1, energy)
                ps.setBoolean(2, depleted)
                ps.setString(3, petId.toString())
                ps.executeUpdate()
            }
        }
    }

    fun listRegisteredByOwner(owner: UUID, limit: Int, offset: Int): List<PetRecord> {
        val sql = """
            SELECT * FROM fablepet_pets
            WHERE owner_uuid = ? AND registered = TRUE
            ORDER BY created_at DESC
            LIMIT ? OFFSET ?
        """.trimIndent()

        return Db.useConnection { c ->
            c.prepareStatement(sql).use { ps ->
                ps.setString(1, owner.toString())
                ps.setInt(2, limit)
                ps.setInt(3, offset)
                ps.executeQuery().use { rs ->
                    val out = ArrayList<PetRecord>()
                    while (rs.next()) out.add(map(rs))
                    out
                }
            }
        }
    }

    fun findById(petId: UUID): PetRecord? {
        val sql = "SELECT * FROM fablepet_pets WHERE pet_id=? LIMIT 1"
        return Db.useConnection { c ->
            c.prepareStatement(sql).use { ps ->
                ps.setString(1, petId.toString())
                ps.executeQuery().use { rs ->
                    if (!rs.next()) null else map(rs)
                }
            }
        }
    }

    private fun map(rs: java.sql.ResultSet): PetRecord {
        fun ts(name: String): Instant = rs.getTimestamp(name).toInstant()

        val ownerRaw = rs.getString("owner_uuid")
        val lvl = rs.getInt("level").let { if (rs.wasNull()) null else it }
        val xp = rs.getLong("exp").let { if (rs.wasNull()) null else it }

        return PetRecord(
            petId = UUID.fromString(rs.getString("pet_id")),
            owner = ownerRaw?.let(UUID::fromString),
            registered = rs.getBoolean("registered"),
            sanctuaryId = rs.getLong("sanctuary_id").let { if (rs.wasNull()) null else it },
            speciesId = rs.getString("species_id"),
            star = rs.getInt("star"),
            personalityId = rs.getString("personality_id"),
            utilityMountable = rs.getBoolean("utility_mountable"),
            utilityPickup = rs.getBoolean("utility_pickup"),
            skillSlots = rs.getInt("skill_slots"),
            level = lvl,
            exp = xp,
            status = PetStatus.valueOf(rs.getString("status")),
            mode = PetMode.valueOf(rs.getString("mode")),
            hunger = rs.getInt("hunger"),
            dirt = rs.getInt("dirt"),
            mood = rs.getString("mood"),
            energy = rs.getInt("energy"),
            energyDepleted = rs.getBoolean("energy_depleted"),
            lastDecayAt = rs.getTimestamp("last_decay_at")?.toInstant(),
            createdAt = ts("created_at"),
            updatedAt = ts("updated_at"),
            statsJson = rs.getString("stats_json")
        )
    }
}
