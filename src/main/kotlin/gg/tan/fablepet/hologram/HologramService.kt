package gg.tan.fablepet.hologram

import gg.tan.fablepet.config.ConfigService
import gg.tan.fablepet.mm.MiniMessageService
import org.bukkit.Bukkit
import org.bukkit.plugin.Plugin
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

class HologramService(
    private val plugin: Plugin,
    private val miniMessage: MiniMessageService,
    private val config: ConfigService
) {
    private val sanctuaries: MutableMap<UUID, TextDisplayHologram> = ConcurrentHashMap()
    private val eggs: MutableMap<UUID, TextDisplayHologram> = ConcurrentHashMap()

    private var taskId: Int? = null

    fun start() {
        if (taskId != null) return

        val intervalTicks = config.configYml.getLong("holograms.update_interval_ticks", 20L).coerceAtLeast(5L)
        taskId = Bukkit.getScheduler().scheduleSyncRepeatingTask(plugin, Runnable {
            tickAll()
        }, intervalTicks, intervalTicks)
    }

    fun shutdown() {
        taskId?.let { Bukkit.getScheduler().cancelTask(it) }
        taskId = null
        for ((_, holo) in sanctuaries) holo.destroyAll()
        for ((_, holo) in eggs) holo.destroyAll()
        sanctuaries.clear()
        eggs.clear()
    }

    fun trackSanctuary(anchorEntityUuid: UUID, textSupplier: () -> String) {
        val height = config.configYml.getDouble("sanctuary.hologram.height_offset", 2.2)
        val range = config.configYml.getDouble("sanctuary.hologram.range", 24.0)

        val holo = TextDisplayHologram(miniMessage, anchorEntityUuid, height, range, textSupplier)
        sanctuaries[anchorEntityUuid]?.destroyAll()
        sanctuaries[anchorEntityUuid] = holo
    }

    fun untrack(anchorEntityUuid: UUID) {
        sanctuaries.remove(anchorEntityUuid)?.destroyAll()
    }

    fun trackEgg(anchorEntityUuid: UUID, textSupplier: () -> String) {
        val height = config.configYml.getDouble("incubator.egg_hologram.height_offset", 1.2)
        val range = config.configYml.getDouble("incubator.egg_hologram.range", 24.0)

        val holo = TextDisplayHologram(miniMessage, anchorEntityUuid, height, range, textSupplier)
        eggs[anchorEntityUuid]?.destroyAll()
        eggs[anchorEntityUuid] = holo
    }

    fun untrackEgg(anchorEntityUuid: UUID) {
        eggs.remove(anchorEntityUuid)?.destroyAll()
    }

    private fun tickAll() {
        for ((_, holo) in sanctuaries) {
            runCatching { holo.tick() }.onFailure { plugin.logger.warning("Sanctuary hologram tick error: ${it.message}") }
        }
        for ((_, holo) in eggs) {
            runCatching { holo.tick() }.onFailure { plugin.logger.warning("Egg hologram tick error: ${it.message}") }
        }
    }
}
