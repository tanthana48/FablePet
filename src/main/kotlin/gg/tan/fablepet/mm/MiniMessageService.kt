package gg.tan.fablepet.mm

import gg.tan.fablepet.config.ConfigService
import gg.tan.fablepet.config.MessagesConfig
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.minimessage.MiniMessage
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver
import org.bukkit.command.CommandSender
import org.bukkit.plugin.java.JavaPlugin

class MiniMessageService(
    private val plugin: JavaPlugin,
    private val config: ConfigService
) {
    private val mm = MiniMessage.miniMessage()

    fun message(key: String, placeholders: Map<String, String> = emptyMap()): Component {
        val rawPrefix = config.messagesYml.getString(MessagesConfig.PREFIX).orEmpty()
        val raw = config.messagesYml.getString(key) ?: "<red>Missing message key:</red> <gray>$key</gray>"
        val merged = if (rawPrefix.isBlank()) raw else "$rawPrefix<reset> $raw"

        return render(merged, placeholders)
    }

    fun render(rawMiniMessage: String, placeholders: Map<String, String> = emptyMap()): Component {
        val resolver = TagResolver.builder().apply {
            for ((k, v) in placeholders) {
                this.resolver(Placeholder.parsed(k, v))
            }
        }.build()
        return mm.deserialize(rawMiniMessage, resolver)
    }

    fun send(sender: CommandSender, key: String, placeholders: Map<String, String> = emptyMap()) {
        sender.sendMessage(message(key, placeholders))
    }

    fun info(rawMiniMessage: String) {
        plugin.logger.info(mm.stripTags(rawMiniMessage))
    }
}
