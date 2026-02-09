package gg.tan.fablepet.commands

import gg.tan.fablepet.config.MessagesConfig
import gg.tan.fablepet.core.Services
import gg.tan.fablepet.items.CustomItemIds
import org.bukkit.command.Command
import org.bukkit.command.CommandExecutor
import org.bukkit.command.CommandSender
import org.bukkit.command.TabCompleter
import org.bukkit.persistence.PersistentDataType
import org.bukkit.plugin.java.JavaPlugin

class FablePetCommand(
    private val plugin: JavaPlugin,
    private val services: Services
) : CommandExecutor, TabCompleter {

    override fun onCommand(sender: CommandSender, command: Command, label: String, args: Array<out String>): Boolean {
        if (!sender.hasPermission("fablepet.admin")) {
            services.miniMessage.send(sender, MessagesConfig.NO_PERMISSION)
            return true
        }

        if (args.isEmpty() || args[0].equals("help", true)) {
            services.miniMessage.send(sender, MessagesConfig.USAGE)
            return true
        }

        when (args[0].lowercase()) {
            "reload" -> {
                services.config.reloadAll()
                services.miniMessage.send(sender, MessagesConfig.RELOADED)
                return true
            }

            "give" -> {
                return handleGive(sender, args.drop(1))
            }

            else -> {
                services.miniMessage.send(sender, MessagesConfig.USAGE)
                return true
            }
        }
    }

    private fun handleGive(sender: CommandSender, args: List<String>): Boolean {
        if (args.isEmpty()) {
            services.miniMessage.send(sender, MessagesConfig.USAGE)
            return true
        }

        when (args[0].lowercase()) {
            "totem" -> {
                val playerName = args.getOrNull(1)
                if (playerName == null) {
                    services.miniMessage.send(sender, MessagesConfig.USAGE)
                    return true
                }
                val target = CommandUtil.findOnlinePlayerExact(playerName)
                if (target == null) {
                    services.miniMessage.send(sender, MessagesConfig.PLAYER_NOT_FOUND, mapOf("player" to playerName))
                    return true
                }
                val level = args.getOrNull(2)?.toIntOrNull()?.coerceAtLeast(1) ?: 1

                val item = services.customItems.create(CustomItemIds.SANCTUARY_TOTEM) { meta ->
                    meta.persistentDataContainer.set(
                        services.keys.sanctuaryLevel,
                        PersistentDataType.INTEGER,
                        level
                    )
                }
                services.customItems.giveOrDrop(target, item)
                services.miniMessage.send(
                    sender,
                    MessagesConfig.GIVE_SUCCESS,
                    mapOf("player" to target.name, "item" to "sanctuary_totem", "amount" to "1")
                )
                return true
            }

            "egg" -> {
                val eggKey = args.getOrNull(1)
                val playerName = args.getOrNull(2)
                if (eggKey == null || playerName == null) {
                    services.miniMessage.send(sender, MessagesConfig.USAGE)
                    return true
                }
                val amount = CommandUtil.parseAmount(args.getOrNull(3), 1)
                if (amount == null) {
                    services.miniMessage.send(sender, MessagesConfig.INVALID_AMOUNT)
                    return true
                }
                val target = CommandUtil.findOnlinePlayerExact(playerName)
                if (target == null) {
                    services.miniMessage.send(sender, MessagesConfig.PLAYER_NOT_FOUND, mapOf("player" to playerName))
                    return true
                }

                val id = CustomItemIds.egg(eggKey)
                if (!hasCustomItemDefinition(id)) {
                    services.miniMessage.send(sender, MessagesConfig.INVALID_KEY, mapOf("key" to eggKey))
                    return true
                }

                repeat(amount) {
                    val item = services.customItems.create(id) { meta ->
                        meta.persistentDataContainer.set(services.keys.eggKey, PersistentDataType.STRING, eggKey)
                    }
                    services.customItems.giveOrDrop(target, item)
                }
                services.miniMessage.send(
                    sender,
                    MessagesConfig.GIVE_SUCCESS,
                    mapOf("player" to target.name, "item" to id, "amount" to amount.toString())
                )
                return true
            }

            "scroll" -> {
                val skillKey = args.getOrNull(1)
                val playerName = args.getOrNull(2)
                if (skillKey == null || playerName == null) {
                    services.miniMessage.send(sender, MessagesConfig.USAGE)
                    return true
                }
                val amount = CommandUtil.parseAmount(args.getOrNull(3), 1)
                if (amount == null) {
                    services.miniMessage.send(sender, MessagesConfig.INVALID_AMOUNT)
                    return true
                }
                val target = CommandUtil.findOnlinePlayerExact(playerName)
                if (target == null) {
                    services.miniMessage.send(sender, MessagesConfig.PLAYER_NOT_FOUND, mapOf("player" to playerName))
                    return true
                }

                val id = CustomItemIds.scroll(skillKey)
                if (!hasCustomItemDefinition(id)) {
                    services.miniMessage.send(sender, MessagesConfig.INVALID_KEY, mapOf("key" to skillKey))
                    return true
                }

                repeat(amount) {
                    val item = services.customItems.create(id) { meta ->
                        meta.persistentDataContainer.set(services.keys.skillKey, PersistentDataType.STRING, skillKey)
                    }
                    services.customItems.giveOrDrop(target, item)
                }
                services.miniMessage.send(
                    sender,
                    MessagesConfig.GIVE_SUCCESS,
                    mapOf("player" to target.name, "item" to id, "amount" to amount.toString())
                )
                return true
            }

            "equip" -> {
                val equipKey = args.getOrNull(1)
                val playerName = args.getOrNull(2)
                if (equipKey == null || playerName == null) {
                    services.miniMessage.send(sender, MessagesConfig.USAGE)
                    return true
                }
                val amount = CommandUtil.parseAmount(args.getOrNull(3), 1)
                if (amount == null) {
                    services.miniMessage.send(sender, MessagesConfig.INVALID_AMOUNT)
                    return true
                }
                val target = CommandUtil.findOnlinePlayerExact(playerName)
                if (target == null) {
                    services.miniMessage.send(sender, MessagesConfig.PLAYER_NOT_FOUND, mapOf("player" to playerName))
                    return true
                }

                val id = CustomItemIds.equipment(equipKey)
                if (!hasCustomItemDefinition(id)) {
                    services.miniMessage.send(sender, MessagesConfig.INVALID_KEY, mapOf("key" to equipKey))
                    return true
                }

                repeat(amount) {
                    val item = services.customItems.create(id) { meta ->
                        meta.persistentDataContainer.set(services.keys.equipKey, PersistentDataType.STRING, equipKey)
                    }
                    services.customItems.giveOrDrop(target, item)
                }
                services.miniMessage.send(
                    sender,
                    MessagesConfig.GIVE_SUCCESS,
                    mapOf("player" to target.name, "item" to id, "amount" to amount.toString())
                )
                return true
            }

            else -> {
                services.miniMessage.send(sender, MessagesConfig.USAGE)
                return true
            }
        }
    }

    private fun hasCustomItemDefinition(id: String): Boolean {
        val items = services.config.customItemsYml.getConfigurationSection("items") ?: return false
        return items.getConfigurationSection(id) != null
    }

    override fun onTabComplete(
        sender: CommandSender,
        command: Command,
        alias: String,
        args: Array<out String>
    ): MutableList<String> {
        if (!sender.hasPermission("fablepet.admin")) return mutableListOf()

        if (args.isEmpty()) return mutableListOf()
        return when (args.size) {
            1 -> listOf("help", "reload", "give").filter { it.startsWith(args[0], true) }.toMutableList()
            2 -> if (args[0].equals("give", true)) {
                listOf("totem", "egg", "scroll", "equip").filter { it.startsWith(args[1], true) }.toMutableList()
            } else mutableListOf()

            else -> mutableListOf()
        }
    }
}
