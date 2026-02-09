package gg.tan.fablepet.sanctuary

import gg.tan.fablepet.db.Db
import gg.tan.fablepet.config.MessagesConfig
import gg.tan.fablepet.core.FablePetKeys
import gg.tan.fablepet.hologram.HologramService
import gg.tan.fablepet.items.CustomItemIds
import gg.tan.fablepet.mm.MiniMessageService
import org.bukkit.Location
import org.bukkit.entity.Player
import org.bukkit.persistence.PersistentDataType
import org.bukkit.plugin.Plugin
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

class SanctuaryService(
    private val plugin: Plugin,
    private val keys: FablePetKeys,
    private val config: gg.tan.fablepet.config.ConfigService,
    private val miniMessage: MiniMessageService,
    private val customItems: gg.tan.fablepet.items.CustomItemService,
    private val sanctuaryRepository: SanctuaryRepository,
    private val incubatorRepository: gg.tan.fablepet.sanctuary.IncubatorRepository,
    private val sanctuaryEntityService: SanctuaryEntityService,
    private val hologramService: HologramService
) {
    private val sanctuaryByEntityUuid: MutableMap<UUID, Long> = ConcurrentHashMap()
    private val recordCacheById: MutableMap<Long, SanctuaryRecord> = ConcurrentHashMap()

    fun startupRestore() {
        val sanctuaries = sanctuaryRepository.listAllActive()
        plugin.logger.info("Restoring sanctuaries: ${sanctuaries.size}")

        for (rec in sanctuaries) {
            recordCacheById[rec.sanctuaryId] = rec

            val loc = rec.toLocation()
            if (loc == null) {
                plugin.logger.warning("Sanctuary ${rec.sanctuaryId} world not loaded: ${rec.world}")
                continue
            }

            val existing = sanctuaryEntityService.resolveEntity(rec.entityUuid)
            val entity = if (existing != null) {
                existing
            } else {
                val spawned = sanctuaryEntityService.spawnSanctuaryEntity(loc)
                sanctuaryRepository.updateEntityUuid(rec.sanctuaryId, spawned.uniqueId)
                spawned
            }

            // Persist sanctuary id on the entity itself (interaction-proof)
            entity.persistentDataContainer.set(keys.sanctuaryId, PersistentDataType.LONG, rec.sanctuaryId)

            sanctuaryByEntityUuid[entity.uniqueId] = rec.sanctuaryId
            hologramService.trackSanctuary(entity.uniqueId) {
                buildSanctuaryHologramText(getSanctuaryLevel(rec.sanctuaryId))
            }
        }

        hologramService.start()
    }

    fun listActiveSanctuaryIds(): List<Long> = recordCacheById.keys.toList()

    fun getSanctuaryLocation(sanctuaryId: Long): Location? {
        val rec = recordCacheById[sanctuaryId] ?: sanctuaryRepository.findById(sanctuaryId) ?: return null
        return rec.toLocation()
    }

    fun buildSanctuaryHologramText(level: Int): String {
        val fmt = config.configYml.getString("sanctuary.hologram.format")
            ?: "<gold>Sanctuary</gold> <gray>Lv.{level}</gray>"
        return fmt.replace("{level}", level.toString())
    }

    fun handlePlaceTotem(player: Player, clicked: Location, faceOffset: Location): Boolean {
        // Run the "do I already have sanctuary" check in a DB transaction to avoid double-place.
        val alreadyHas = Db.inTransaction { _ ->
            sanctuaryRepository.findActiveByOwner(player.uniqueId) != null
        }

        if (alreadyHas) {
            miniMessage.send(player, "sanctuary_place_denied")
            return true
        }

        val held = player.inventory.itemInMainHand
        if (!customItems.isCustomItem(held, CustomItemIds.SANCTUARY_TOTEM)) return false

        val level = held.itemMeta?.persistentDataContainer?.get(keys.sanctuaryLevel, PersistentDataType.INTEGER) ?: 1

        val consume = config.configYml.getBoolean("sanctuary.consume_totem_on_place", true)
        if (consume) {
            if (!customItems.consumeHeldItem(player, 1)) return true
        }

        val placeLoc = faceOffset.clone()
        placeLoc.yaw = player.location.yaw
        placeLoc.pitch = player.location.pitch

        val entity = sanctuaryEntityService.spawnSanctuaryEntity(placeLoc)

        val sanctuaryId = sanctuaryRepository.insert(
            owner = player.uniqueId,
            world = entity.world.name,
            x = entity.location.x,
            y = entity.location.y,
            z = entity.location.z,
            yaw = entity.location.yaw,
            pitch = entity.location.pitch,
            level = level,
            entityUuid = entity.uniqueId
        )
        incubatorRepository.ensureRowExists(sanctuaryId)

        // Persist sanctuary id on the entity itself
        entity.persistentDataContainer.set(keys.sanctuaryId, PersistentDataType.LONG, sanctuaryId)

        val record = sanctuaryRepository.findById(sanctuaryId) ?: error("Inserted sanctuary not found")
        recordCacheById[sanctuaryId] = record

        sanctuaryByEntityUuid[entity.uniqueId] = sanctuaryId
        hologramService.trackSanctuary(entity.uniqueId) { buildSanctuaryHologramText(level) }

        miniMessage.send(player, "sanctuary_placed", mapOf("level" to level.toString()))
        return true
    }

    fun getSanctuaryIdByEntity(entityUuid: UUID): Long? = sanctuaryByEntityUuid[entityUuid]

    fun getSanctuaryOwner(sanctuaryId: Long): UUID? {
        return recordCacheById[sanctuaryId]?.owner ?: sanctuaryRepository.findById(sanctuaryId)?.owner
    }

    fun getSanctuaryLevel(sanctuaryId: Long): Int {
        return recordCacheById[sanctuaryId]?.level ?: sanctuaryRepository.findById(sanctuaryId)?.level ?: 1
    }

    fun removeSanctuaryById(requester: Player, sanctuaryId: Long): Boolean {
        val rec = sanctuaryRepository.findById(sanctuaryId) ?: return false
        if (rec.isRemoved()) return false
        if (rec.owner != requester.uniqueId) return false

        rec.entityUuid?.let { uuid ->
            sanctuaryEntityService.resolveEntity(uuid)?.remove()
            hologramService.untrack(uuid)
            sanctuaryByEntityUuid.remove(uuid)
        }

        val updated = sanctuaryRepository.softRemove(sanctuaryId)
        if (updated <= 0) {
            plugin.logger.warning("Sanctuary softRemove affected 0 rows for sanctuaryId=$sanctuaryId")
            return false
        }

        recordCacheById.remove(sanctuaryId)

        val item = customItems.create(CustomItemIds.SANCTUARY_TOTEM) { meta ->
            meta.persistentDataContainer.set(keys.sanctuaryLevel, PersistentDataType.INTEGER, rec.level)
        }
        customItems.giveOrDrop(requester, item)

        miniMessage.send(requester, "sanctuary_removed", mapOf("level" to rec.level.toString()))
        return true
    }

    fun isProtected(entityUuid: UUID): Boolean = sanctuaryByEntityUuid.containsKey(entityUuid)
}
