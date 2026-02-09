package gg.tan.fablepet.companion

import gg.tan.fablepet.events.EventBus
import gg.tan.fablepet.events.fable.FableCompanionSetEvent
import gg.tan.fablepet.events.fable.FableCompanionUnsetEvent
import gg.tan.fablepet.events.fable.FableEnergyDepletedEvent
import gg.tan.fablepet.pets.PetMode
import gg.tan.fablepet.pets.PetService
import gg.tan.fablepet.sanctuary.SanctuaryService
import org.bukkit.Bukkit
import org.bukkit.entity.Player
import org.bukkit.plugin.Plugin
import java.util.UUID
import kotlin.math.max

class CompanionService(
    private val plugin: Plugin,
    private val config: gg.tan.fablepet.config.ConfigService,
    private val sanctuaryService: SanctuaryService,
    private val petService: PetService,
    private val playerCompanionRepo: PlayerCompanionRepository,
    private val entityService: CompanionEntityService
) {
    private val taskId: Int

    init {
        val interval = config.configYml.getLong("companion.tick_interval_ticks", 20L).coerceAtLeast(10L)
        taskId = Bukkit.getScheduler().scheduleSyncRepeatingTask(plugin, Runnable { tick() }, interval, interval)
    }

    fun shutdown() {
        Bukkit.getScheduler().cancelTask(taskId)
    }

    fun setCompanion(owner: Player, petId: UUID): Boolean {
        val pet = petService.getPet(petId) ?: return false
        if (pet.owner != owner.uniqueId) return false
        if (!pet.registered) return false
        if (pet.mode != PetMode.RESIDENT_ACTIVE) return false

        // Energy gate: if depleted, must be >80% to allow
        val maxEnergy = config.configYml.getInt("pets.energy.max", 100).coerceAtLeast(1)
        val recoverThreshold = (maxEnergy * config.configYml.getDouble("pets.energy.recover_threshold_ratio", 0.8)).toInt()
        if (pet.energyDepleted && pet.energy <= recoverThreshold) return false

        // Only one companion
        playerCompanionRepo.get(owner.uniqueId)?.let { existing ->
            if (existing != petId) unsetCompanion(owner)
        }

        val mythicId = config.configYml.getString("species_entities.${pet.speciesId}.mythicmob_id")?.trim().orEmpty()
        if (mythicId.isBlank()) return false

        val spawnLoc = owner.location.clone().add(0.8, 0.0, 0.8)
        val entity = entityService.spawnForPet(petId, mythicId, spawnLoc) ?: return false

        if (!petService.setMode(owner.uniqueId, petId, PetMode.COMPANION)) {
            entity.remove()
            entityService.despawnForPet(petId)
            return false
        }

        playerCompanionRepo.set(owner.uniqueId, petId)
        EventBus.call(FableCompanionSetEvent(petId, owner.uniqueId))
        return true
    }

    fun unsetCompanion(owner: Player): Boolean {
        val current = playerCompanionRepo.get(owner.uniqueId) ?: return false
        entityService.despawnForPet(current)
        playerCompanionRepo.clear(owner.uniqueId)

        // set mode back to resident inactive by default (still must be activated again)
        petService.setMode(owner.uniqueId, current, PetMode.RESIDENT_INACTIVE)
        EventBus.call(FableCompanionUnsetEvent(current, owner.uniqueId))
        return true
    }

    private fun tick() {
        val maxEnergy = config.configYml.getInt("pets.energy.max", 100).coerceAtLeast(1)
        val drainPerTick = config.configYml.getInt("pets.energy.drain_per_tick", 1).coerceAtLeast(0)
        val regenPerTick = config.configYml.getInt("pets.energy.regen_per_tick", 1).coerceAtLeast(0)
        val recoverThreshold = (maxEnergy * config.configYml.getDouble("pets.energy.recover_threshold_ratio", 0.8)).toInt()

        for (p in plugin.server.onlinePlayers) {
            val petId = playerCompanionRepo.get(p.uniqueId)
            if (petId != null) {
                // companion tick: follow + energy drain
                val pet = petService.getPet(petId) ?: continue

                // follow correction (teleport if far)
                val eUuid = entityService.getEntityUuid(petId)
                val e = eUuid?.let { p.world.getEntity(it) }
                if (e != null) {
                    val distSq = e.location.distanceSquared(p.location)
                    val maxDistSq = config.configYml.getDouble("companion.follow.max_distance", 12.0).let { it * it }
                    if (distSq > maxDistSq) {
                        e.teleport(p.location.clone().add(0.8, 0.0, 0.8))
                    }
                }

                val newEnergy = max(0, pet.energy - drainPerTick)
                if (newEnergy != pet.energy) {
                    val depletedNow = newEnergy == 0
                    petService.updateEnergyAndDepleted(petId, newEnergy, pet.energyDepleted || depletedNow)
                    if (depletedNow) {
                        // force return
                        entityService.despawnForPet(petId)
                        playerCompanionRepo.clear(p.uniqueId)
                        petService.setMode(p.uniqueId, petId, PetMode.RESIDENT_INACTIVE)
                        EventBus.call(FableEnergyDepletedEvent(petId, p.uniqueId))
                        EventBus.call(FableCompanionUnsetEvent(petId, p.uniqueId))
                    }
                }
            } else {
                // regen tick for registered pets? (minimal: regen only the "selected last companion" is not tracked)
                // We implement regen for all pets in later care tick; for now, regen only if player has a pet open in UI etc.
                // Here: optional lightweight regen for owner's registered pets near sanctuary is out of scope.
            }
        }

        // Global regen/depleted recovery (safe, batched-ish): just scan companion owners is not enough.
        // Minimal viable: provide an API method to regen elsewhere; actual care tick milestone will do proper batching.
        // For now we do a small scan of recent pets is omitted.
        // ... existing code ...
    }
}
