package gg.tan.fablepet.config

import org.bukkit.configuration.file.YamlConfiguration
import org.bukkit.plugin.java.JavaPlugin
import java.io.File

class ConfigService(private val plugin: JavaPlugin) {

    lateinit var configYml: YamlConfiguration
        private set
    lateinit var messagesYml: YamlConfiguration
        private set
    lateinit var customItemsYml: YamlConfiguration
        private set
    lateinit var guiYml: YamlConfiguration
        private set

    fun loadAll() {
        ensureDefaults()
        reloadAll()
        validateOrThrow()
    }

    fun reloadAll() {
        configYml = YamlConfiguration.loadConfiguration(file("config.yml"))
        messagesYml = YamlConfiguration.loadConfiguration(file("messages.yml"))
        customItemsYml = YamlConfiguration.loadConfiguration(file("custom_items.yml"))
        guiYml = YamlConfiguration.loadConfiguration(file("gui.yml"))
    }

    fun file(name: String): File = File(plugin.dataFolder, name)

    private fun ensureDefaults() {
        if (!plugin.dataFolder.exists()) plugin.dataFolder.mkdirs()

        copyResourceIfMissing("config.yml")
        copyResourceIfMissing("messages.yml")
        copyResourceIfMissing("custom_items.yml")
        copyResourceIfMissing("gui.yml")

        // Stubs for later milestones
        copyResourceIfMissing("eggs.yml")
        copyResourceIfMissing("species.yml")
        copyResourceIfMissing("skills.yml")
        copyResourceIfMissing("equipment.yml")
        copyResourceIfMissing("items.yml")
        copyResourceIfMissing("personalities.yml")
        copyResourceIfMissing("mood.yml")
    }

    private fun copyResourceIfMissing(resourcePath: String) {
        val out = file(resourcePath)
        if (out.exists()) return
        plugin.saveResource(resourcePath, false)
    }

    private fun validateOrThrow() {
        val jdbcUrl = configYml.getString("database.jdbc_url")?.trim().orEmpty()
        val user = configYml.getString("database.username")?.trim().orEmpty()

        require(jdbcUrl.isNotBlank()) { "config.yml: database.jdbc_url is required" }
        require(user.isNotBlank()) { "config.yml: database.username is required" }

        val itemsSection = customItemsYml.getConfigurationSection("items")
            ?: error("custom_items.yml: missing 'items:' section")
        if (itemsSection.getKeys(false).isEmpty()) {
            error("custom_items.yml: 'items' section is empty")
        }

        val menus = guiYml.getConfigurationSection("menus")
            ?: error("gui.yml: missing 'menus:' section")
        if (menus.getKeys(false).isEmpty()) {
            error("gui.yml: 'menus' section is empty")
        }
    }
}
