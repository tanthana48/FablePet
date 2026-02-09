package gg.tan.fablepet.sanctuary.listeners

import gg.tan.fablepet.sanctuary.ui.SanctuaryUiService
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.player.PlayerInteractAtEntityEvent
import org.bukkit.event.player.PlayerInteractEntityEvent
import org.bukkit.plugin.Plugin

class SanctuaryInteractListener(
    private val plugin: Plugin,
    private val ui: SanctuaryUiService
) : Listener {

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = false)
    fun onInteractEntity(e: PlayerInteractEntityEvent) {
        val handled = ui.tryOpenFromEntity(e.player, e.rightClicked.uniqueId)
        if (handled) e.isCancelled = true
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = false)
    fun onInteractAtEntity(e: PlayerInteractAtEntityEvent) {
        val handled = ui.tryOpenFromEntity(e.player, e.rightClicked.uniqueId)
        if (handled) e.isCancelled = true
    }
}
