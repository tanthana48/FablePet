package gg.tan.fablepet.incubator

import gg.tan.fablepet.events.EventBus
import gg.tan.fablepet.events.incubator.EggCollectEvent
import gg.tan.fablepet.events.incubator.EggIncubateFinishEvent
import gg.tan.fablepet.events.incubator.EggIncubateStartEvent
import gg.tan.fablepet.hologram.HologramService
import gg.tan.fablepet.pets.PetService
import gg.tan.fablepet.pets.items.PetItemService
import gg.tan.fablepet.sanctuary.SanctuaryEntityService
import gg.tan.fablepet.sanctuary.SanctuaryService
import gg.tan.fablepet.util.WeightedPicker
import io.lumine.mythic.bukkit.MythicBukkit
import org.bukkit.Bukkit
import org.bukkit.Location
import org.bukkit.entity.LivingEntity
import org.bukkit.entity.Player
import org.bukkit.plugin.Plugin
import java.time.Duration
import java.time.Instant
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

class IncubatorService(
    private val plugin: Plugin,
    private val config: gg.tan.fablepet.config.ConfigService,
    private val miniMessage: gg.tan.fablepet.mm.MiniMessageService,
    private val sanctuaryService: SanctuaryService,
    private val sanctuaryEntityService: SanctuaryEntityService,
    private val hologramService: HologramService,
    private val eggConfigService: EggConfigService,
    private val incubatorRepository: IncubatorRepository,
    private val petService: PetService,
    private val petItemService: PetItemService
) {
    private data class RuntimeEgg(
        val sanctuaryId: Long,
        val eggKey: String,
        val eggEntityUuid: UUID
    )

    private val eggByEntity: MutableMap<UUID, RuntimeEgg> = ConcurrentHashMap()
    private val tickTaskId: Int

    init {
        restoreAll()
        val interval = config.configYml.getLong("incubator.tick_interval_ticks", 20L).coerceAtLeast(10L)
        tickTaskId = Bukkit.getScheduler().scheduleSyncRepeatingTask(plugin, Runnable {
            tick()
        }, interval, interval)
    }

    fun shutdown() {
        Bukkit.getScheduler().cancelTask(tickTaskId)
        // holograms are owned by HologramService; untrack eggs we know
        for ((uuid, _) in eggByEntity) hologramService.untrackEgg(uuid)
        eggByEntity.clear()
    }

    fun isEggEntity(uuid: UUID): Boolean = eggByEntity.containsKey(uuid)

    fun getRecord(sanctuaryId: Long): IncubatorRecord? = incubatorRepository.getBySanctuaryId(sanctuaryId)

    fun open(player: org.bukkit.entity.Player, sanctuaryId: Long) {
        // GUI open handled by GuiEngine; this service only mutates state.
        // left here as a hook for later.
    }

    fun setWaitConfirm(sanctuaryId: Long, eggKey: String) {
        incubatorRepository.setWaitConfirm(sanctuaryId, eggKey)
    }

    fun confirmStart(sanctuaryId: Long): Boolean {
        val rec = incubatorRepository.getBySanctuaryId(sanctuaryId) ?: return false
        if (rec.state != IncubatorState.WAIT_CONFIRM) return false
        val eggKey = rec.eggKey ?: return false

        val eggCfg = eggConfigService.get(eggKey) ?: return false

        val sanctuaryLoc = sanctuaryService.getSanctuaryLocation(sanctuaryId) ?: return false
        val eggSpawnLoc = sanctuaryLoc.clone().add(
            0.0,
            config.configYml.getDouble("incubator.egg_spawn.y_offset", 0.8),
            0.0
        )

        val usedMythicId = WeightedPicker.pick(eggCfg.eggMythicMobPool)
        val entity = spawnMythicEgg(usedMythicId, eggSpawnLoc) ?: return false

        val start = Instant.now()
        val end = start.plusSeconds(eggCfg.hatchTimeSeconds)

        incubatorRepository.setIncubating(
            sanctuaryId = sanctuaryId,
            eggKey = eggKey,
            start = start,
            end = end,
            eggEntityUuid = entity.uniqueId,
            mythicIdUsed = usedMythicId
        )

        eggByEntity[entity.uniqueId] = RuntimeEgg(sanctuaryId, eggKey, entity.uniqueId)
        trackEggHologram(entity.uniqueId, sanctuaryId)

        EventBus.call(EggIncubateStartEvent(sanctuaryId, eggKey))
        return true
    }

    fun cancelWaitConfirm(sanctuaryId: Long): Boolean {
        val rec = incubatorRepository.getBySanctuaryId(sanctuaryId) ?: return false
        if (rec.state != IncubatorState.WAIT_CONFIRM) return false
        incubatorRepository.clearToEmpty(sanctuaryId)
        return true
    }

    fun collect(player: Player, sanctuaryId: Long): UUID? {
        val rec = incubatorRepository.getBySanctuaryId(sanctuaryId) ?: return null
        if (rec.state != IncubatorState.READY) return null
        val eggKey = rec.eggKey ?: return null

        // Create ownerless pet in DB
        val petId = petService.createOwnerlessFromEggCollect(eggKey)
        val pet = petService.getPet(petId) ?: return null

        // Give pet item to collector
        val petItem = petItemService.createPetItem(pet)
        val leftovers = player.inventory.addItem(petItem)
        if (leftovers.isNotEmpty()) {
            for ((_, stack) in leftovers) player.world.dropItemNaturally(player.location, stack)
        }

        // Cleanup egg entity + incubator state
        rec.eggEntityUuid?.let { uuid ->
            sanctuaryEntityService.resolveEntity(uuid)?.remove()
            hologramService.untrackEgg(uuid)
            eggByEntity.remove(uuid)
        }
        incubatorRepository.clearToEmpty(sanctuaryId)

        EventBus.call(EggCollectEvent(sanctuaryId, eggKey, petId))
        return petId
    }

    private fun tick() {
        val sanctuaries = sanctuaryService.listActiveSanctuaryIds()
        val now = Instant.now()

        for (sid in sanctuaries) {
            val rec = incubatorRepository.getBySanctuaryId(sid) ?: continue
            if (rec.state == IncubatorState.INCUBATING && rec.endTime != null) {
                if (!now.isBefore(rec.endTime)) {
                    incubatorRepository.setReady(sid)
                    rec.eggKey?.let { EventBus.call(EggIncubateFinishEvent(sid, it)) }
                    rec.eggEntityUuid?.let { uuid -> trackEggHologram(uuid, sid) }
                }
            }
        }
    }

    private fun restoreAll() {
        eggConfigService.reload()

        for (sid in sanctuaryService.listActiveSanctuaryIds()) {
            val rec = incubatorRepository.getBySanctuaryId(sid) ?: continue
            if (rec.state == IncubatorState.INCUBATING || rec.state == IncubatorState.READY) {
                val eggKey = rec.eggKey ?: continue
                val eggCfg = eggConfigService.get(eggKey) ?: continue

                val existing = sanctuaryEntityService.resolveEntity(rec.eggEntityUuid)
                val eggEntity = if (existing != null) {
                    existing
                } else {
                    val loc = sanctuaryService.getSanctuaryLocation(sid) ?: continue
                    val eggSpawnLoc = loc.clone().add(0.0, config.configYml.getDouble("incubator.egg_spawn.y_offset", 0.8), 0.0)

                    val mythic = rec.eggMythicIdUsed?.takeIf { it.isNotBlank() }
                        ?: WeightedPicker.pick(eggCfg.eggMythicMobPool)

                    val spawned = spawnMythicEgg(mythic, eggSpawnLoc) ?: continue

                    // Update DB with new entity uuid if it changed
                    val start = rec.startTime ?: Instant.now()
                    val end = rec.endTime ?: Instant.now().plusSeconds(eggCfg.hatchTimeSeconds)
                    incubatorRepository.setIncubating(
                        sanctuaryId = sid,
                        eggKey = eggKey,
                        start = start,
                        end = end,
                        eggEntityUuid = spawned.uniqueId,
                        mythicIdUsed = mythic
                    )
                    spawned
                }

                eggByEntity[eggEntity.uniqueId] = RuntimeEgg(sid, eggKey, eggEntity.uniqueId)
                trackEggHologram(eggEntity.uniqueId, sid)
            }
        }
    }

    private fun spawnMythicEgg(mythicId: String, location: Location): LivingEntity? {
        val mm = MythicBukkit.inst()
        val spawned = mm.mobManager.spawnMob(mythicId, location) ?: return null
        return spawned.entity.bukkitEntity as? LivingEntity
    }

    private fun trackEggHologram(eggEntityUuid: UUID, sanctuaryId: Long) {
        hologramService.trackEgg(eggEntityUuid) {
            val rec = incubatorRepository.getBySanctuaryId(sanctuaryId) ?: return@trackEgg "<gray>…</gray>"
            val eggKey = rec.eggKey ?: return@trackEgg "<gray>…</gray>"
            val eggCfg = eggConfigService.get(eggKey) ?: return@trackEgg "<gray>…</gray>"

            when (rec.state) {
                IncubatorState.INCUBATING -> {
                    val left = rec.endTime?.let { Duration.between(Instant.now(), it) } ?: Duration.ZERO
                    val safe = if (left.isNegative) Duration.ZERO else left
                    eggCfg.hologramIncubating.replace("{time_left}", formatDuration(safe))
                }
                IncubatorState.READY -> eggCfg.hologramReady
                else -> "<gray>…</gray>"
            }
        }
    }

    private fun formatDuration(d: Duration): String {
        val total = d.toSeconds().coerceAtLeast(0)
        val m = total / 60
        val s = total % 60
        return "%d:%02d".format(m, s)
    }
}
