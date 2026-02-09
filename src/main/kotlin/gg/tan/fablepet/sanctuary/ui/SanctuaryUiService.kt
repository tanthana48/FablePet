package gg.tan.fablepet.sanctuary.ui

import gg.tan.fablepet.core.FablePetKeys
import gg.tan.fablepet.gui.GuiEngine
import gg.tan.fablepet.gui.GuiSession
import gg.tan.fablepet.mm.MiniMessageService
import gg.tan.fablepet.sanctuary.SanctuaryService
import org.bukkit.Bukkit
import org.bukkit.entity.Player
import org.bukkit.persistence.PersistentDataType
import org.bukkit.plugin.Plugin
import java.util.UUID

class SanctuaryUiService(
    private val plugin: Plugin,
    private val miniMessage: MiniMessageService,
    private val config: gg.tan.fablepet.config.ConfigService,
    private val gui: GuiEngine,
    private val sanctuaryService: SanctuaryService,
    private val keys: FablePetKeys
) {
    fun tryOpenFromEntity(player: Player, entityUuid: UUID): Boolean {
        val entity = player.world.getEntity(entityUuid) ?: run {
            // try other worlds as fallback
            plugin.server.worlds.asSequence().mapNotNull { it.getEntity(entityUuid) }.firstOrNull()
        } ?: return false

        val sanctuaryId = entity.persistentDataContainer.get(keys.sanctuaryId, PersistentDataType.LONG)
            ?: sanctuaryService.getSanctuaryIdByEntity(entityUuid)
            ?: return false

        val owner = sanctuaryService.getSanctuaryOwner(sanctuaryId) ?: return false
        val mode = config.configYml.getString("sanctuary.interact_non_owner", "deny")!!.trim().lowercase()
        val isOwner = owner == player.uniqueId

        if (!isOwner) {
            when (mode) {
                "deny" -> {
                    miniMessage.send(player, "sanctuary_not_owner")
                    return true
                }
                "readonly" -> {
                    gui.open(player, "sanctuary_main", GuiSession(menuId = "sanctuary_main", sanctuaryId = sanctuaryId, readonly = true))
                    return true
                }
                "allow" -> {
                    gui.open(player, "sanctuary_main", GuiSession(menuId = "sanctuary_main", sanctuaryId = sanctuaryId, readonly = false))
                    return true
                }
                else -> {
                    miniMessage.send(player, "sanctuary_not_owner")
                    return true
                }
            }
        }

        gui.open(player, "sanctuary_main", GuiSession(menuId = "sanctuary_main", sanctuaryId = sanctuaryId, readonly = false))
        return true
    }
}
