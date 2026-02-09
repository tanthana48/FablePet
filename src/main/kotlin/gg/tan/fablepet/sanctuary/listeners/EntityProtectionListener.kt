package gg.tan.fablepet.sanctuary.listeners

import gg.tan.fablepet.incubator.IncubatorService
import gg.tan.fablepet.companion.CompanionEntityService
import gg.tan.fablepet.sanctuary.SanctuaryService
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.entity.EntityDamageByEntityEvent
import org.bukkit.event.entity.EntityDamageEvent
import org.bukkit.plugin.Plugin

class EntityProtectionListener(
    private val plugin: Plugin,
    private val sanctuaryService: SanctuaryService,
    private val incubatorService: IncubatorService,
    private val companionEntityService: CompanionEntityService,
    private val config: gg.tan.fablepet.config.ConfigService
) : Listener {

    @EventHandler(ignoreCancelled = true)
    fun onDamage(e: EntityDamageEvent) {
        val protectSanctuary = config.configYml.getBoolean("sanctuary.protect_entity", true)
        val protectEgg = config.configYml.getBoolean("incubator.protect_egg_entity", true)
        val protectPets = config.configYml.getBoolean("pets.protect_entities", true)

        val uuid = e.entity.uniqueId
        if (protectSanctuary && sanctuaryService.isProtected(uuid)) {
            e.isCancelled = true
            return
        }
        if (protectEgg && incubatorService.isEggEntity(uuid)) {
            e.isCancelled = true
            return
        }
        if (protectPets && companionEntityService.resolvePetIdFromEntity(e.entity) != null) {
            e.isCancelled = true
            return
        }
    }

    @EventHandler(ignoreCancelled = true)
    fun onDamageByEntity(e: EntityDamageByEntityEvent) {
        onDamage(e)
    }
}
