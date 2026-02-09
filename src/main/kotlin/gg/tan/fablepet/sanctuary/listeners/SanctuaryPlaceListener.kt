package gg.tan.fablepet.sanctuary.listeners

import gg.tan.fablepet.sanctuary.SanctuaryService
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.block.Action
import org.bukkit.event.player.PlayerInteractEvent
import org.bukkit.inventory.EquipmentSlot
import org.bukkit.plugin.Plugin

class SanctuaryPlaceListener(
    private val plugin: Plugin,
    private val sanctuaryService: SanctuaryService
) : Listener {

    @EventHandler(ignoreCancelled = true)
    fun onInteract(e: PlayerInteractEvent) {
        if (e.hand != EquipmentSlot.HAND) return
        if (e.action != Action.RIGHT_CLICK_BLOCK) return
        val clicked = e.clickedBlock ?: return

        val player = e.player
        val targetLoc = clicked.location.clone().add(0.5, 1.0, 0.5)
        val placedLoc = targetLoc.clone().add(e.blockFace.modX.toDouble(), e.blockFace.modY.toDouble(), e.blockFace.modZ.toDouble())

        val handled = sanctuaryService.handlePlaceTotem(player, clicked.location, placedLoc)
        if (handled) e.isCancelled = true
    }
}
