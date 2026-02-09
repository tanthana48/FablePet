package gg.tan.fablepet.sanctuary

import io.lumine.mythic.bukkit.MythicBukkit
import org.bukkit.Location
import org.bukkit.entity.Entity
import org.bukkit.entity.LivingEntity
import org.bukkit.plugin.Plugin
import java.util.UUID

class SanctuaryEntityService(
    private val plugin: Plugin,
    private val config: gg.tan.fablepet.config.ConfigService
) {
    fun spawnSanctuaryEntity(location: Location): LivingEntity {
        val mythicId = config.configYml.getString("sanctuary.mythic_id")?.trim().orEmpty()
        require(mythicId.isNotBlank()) { "config.yml: sanctuary.mythic_id is required" }

        val mm = MythicBukkit.inst()
        val spawned = mm.mobManager.spawnMob(mythicId, location)
            ?: error("Failed to spawn MythicMob sanctuary mythic_id=$mythicId")

        val entity = spawned.entity.bukkitEntity
        require(entity is LivingEntity) { "Sanctuary MythicMob must be a LivingEntity" }
        return entity
    }

    fun resolveEntity(uuid: UUID?): Entity? {
        if (uuid == null) return null
        for (w in plugin.server.worlds) {
            val e = w.getEntity(uuid)
            if (e != null) return e
        }
        return null
    }
}
