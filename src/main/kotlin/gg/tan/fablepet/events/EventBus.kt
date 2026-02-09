package gg.tan.fablepet.events

import org.bukkit.Bukkit
import org.bukkit.event.Event

object EventBus {
    fun call(event: Event) {
        Bukkit.getPluginManager().callEvent(event)
    }
}
