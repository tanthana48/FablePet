package gg.tan.fablepet

import gg.tan.fablepet.commands.FablePetCommand
import gg.tan.fablepet.core.Services
import org.bukkit.plugin.java.JavaPlugin

class FablePet : JavaPlugin() {

    lateinit var services: Services
        private set

    override fun onEnable() {
        if (!server.pluginManager.isPluginEnabled("MythicMobs")) {
            logger.severe("MythicMobs is a hard dependency but is not enabled. Disabling FablePet.")
            server.pluginManager.disablePlugin(this)
            return
        }
        if (!server.pluginManager.isPluginEnabled("packetevents")) {
            logger.severe("PacketEvents is a hard dependency but is not enabled. Disabling FablePet.")
            server.pluginManager.disablePlugin(this)
            return
        }

        services = Services.bootstrap(this)
        services.database.start()

        services.sanctuaryService.startupRestore()

        val cmd = FablePetCommand(this, services)
        getCommand("fablepet")?.setExecutor(cmd)
        getCommand("fablepet")?.tabCompleter = cmd

        logger.info("FablePet enabled.")
    }

    override fun onDisable() {
        if (::services.isInitialized) {
            services.shutdown()
        }
        logger.info("FablePet disabled.")
    }
}