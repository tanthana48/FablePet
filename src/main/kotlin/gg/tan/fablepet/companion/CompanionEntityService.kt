package gg.tan.fablepet.companion

import gg.tan.fablepet.core.FablePetKeys
import io.lumine.mythic.bukkit.MythicBukkit
import org.bukkit.Location
import org.bukkit.entity.LivingEntity
import org.bukkit.persistence.PersistentDataType
import org.bukkit.plugin.Plugin
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

class CompanionEntityService(
    private val plugin: Plugin,
    private val keys: FablePetKeys,
    private val config: gg.tan.fablepet.config.ConfigService
) {
    private val companionEntityByPetId: MutableMap<UUID, UUID> = ConcurrentHashMap()

    fun getEntityUuid(petId: UUID): UUID? = companionEntityByPetId[petId]

    fun spawnForPet(petId: UUID, mythicMobId: String, location: Location): LivingEntity? {
        val spawned = MythicBukkit.inst().mobManager.spawnMob(mythicMobId, location) ?: return null
        val e = spawned.entity.bukkitEntity as? LivingEntity ?: return null

        val meta = e.persistentDataContainer
        meta.set(keys.petEntityPetId, PersistentDataType.STRING, petId.toString())

        companionEntityByPetId[petId] = e.uniqueId
        return e
    }

    fun despawnForPet(petId: UUID) {
        val uuid = companionEntityByPetId.remove(petId) ?: return
        for (w in plugin.server.worlds) {
            val e = w.getEntity(uuid)
            if (e != null) {
                e.remove()
                return
            }
        }
    }

    fun resolvePetIdFromEntity(entity: org.bukkit.entity.Entity): UUID? {
        val raw = entity.persistentDataContainer.get(keys.petEntityPetId, PersistentDataType.STRING) ?: return null
        return runCatching { UUID.fromString(raw) }.getOrNull()
    }
}
