package gg.tan.fablepet.commands

import org.bukkit.Bukkit
import org.bukkit.command.CommandSender
import org.bukkit.entity.Player

object CommandUtil {
    fun requirePlayer(sender: CommandSender): Player? = sender as? Player

    fun findOnlinePlayerExact(name: String): Player? = Bukkit.getPlayerExact(name)

    fun parseAmount(raw: String?, default: Int): Int? {
        if (raw == null) return default
        val v = raw.toIntOrNull() ?: return null
        if (v <= 0) return null
        return v
    }
}
