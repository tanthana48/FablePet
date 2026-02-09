package gg.tan.fablepet.incubator

import gg.tan.fablepet.core.FablePetKeys
import gg.tan.fablepet.items.CustomItemService
import gg.tan.fablepet.mm.MiniMessageService
import gg.tan.fablepet.util.WeightedEntry
import org.bukkit.configuration.ConfigurationSection
import org.bukkit.inventory.ItemStack
import org.bukkit.persistence.PersistentDataType
import org.bukkit.plugin.Plugin

class EggConfigService(
    private val plugin: Plugin,
    private val config: gg.tan.fablepet.config.ConfigService,
    private val miniMessage: MiniMessageService,
    private val keys: FablePetKeys,
    private val customItems: CustomItemService
) {
    private var cache: Map<String, EggConfig> = emptyMap()

    fun reload() {
        // eggs.yml is a stub currently; load via Bukkit YamlConfiguration from file
        val yml = org.bukkit.configuration.file.YamlConfiguration.loadConfiguration(config.file("eggs.yml"))
        val root = yml.getConfigurationSection("eggs") ?: run {
            cache = emptyMap()
            return
        }

        val out = HashMap<String, EggConfig>()
        for (eggKey in root.getKeys(false)) {
            val sec = root.getConfigurationSection(eggKey) ?: continue
            out[eggKey] = parseEgg(eggKey, sec)
        }
        cache = out
    }

    init {
        reload()
    }

    fun get(eggKey: String): EggConfig? = cache[eggKey]

    fun isEggItem(item: ItemStack?): Boolean {
        if (item == null) return false
        val id = customItems.identifyId(item) ?: return false
        if (!id.startsWith("egg:")) return false
        val meta = item.itemMeta ?: return false
        val key = meta.persistentDataContainer.get(keys.eggKey, PersistentDataType.STRING)
            ?: id.removePrefix("egg:")
        return cache.containsKey(key)
    }

    fun resolveEggKey(item: ItemStack): String? {
        val meta = item.itemMeta ?: return null
        val pdcKey = meta.persistentDataContainer.get(keys.eggKey, PersistentDataType.STRING)
        if (!pdcKey.isNullOrBlank()) return pdcKey
        val id = customItems.identifyId(item) ?: return null
        if (!id.startsWith("egg:")) return null
        return id.removePrefix("egg:")
    }

    private fun parseEgg(eggKey: String, sec: ConfigurationSection): EggConfig {
        val hatch = sec.getLong("hatch_time_seconds", 300L).coerceAtLeast(1L)
        val species = parseWeightedStringList(sec.getConfigurationSection("species_pool"))
        val mobs = parseWeightedStringList(sec.getConfigurationSection("egg_mythicmob_pool"))

        require(species.isNotEmpty()) { "eggs.yml egg=$eggKey species_pool is empty" }
        require(mobs.isNotEmpty()) { "eggs.yml egg=$eggKey egg_mythicmob_pool is empty" }

        val holoInc = sec.getString("hologram.incubating") ?: "<gray>Incubating…</gray> <white>{time_left}</white>"
        val holoReady = sec.getString("hologram.ready") ?: "<green>Ready!</green> <yellow>Click Collect</yellow>"

        return EggConfig(
            eggKey = eggKey,
            hatchTimeSeconds = hatch,
            speciesPool = species,
            eggMythicMobPool = mobs,
            hologramIncubating = holoInc,
            hologramReady = holoReady
        )
    }

    private fun parseWeightedStringList(sec: ConfigurationSection?): List<WeightedEntry<String>> {
        if (sec == null) return emptyList()
        val out = ArrayList<WeightedEntry<String>>()
        for (k in sec.getKeys(false)) {
            val w = sec.getDouble(k, 0.0)
            if (w <= 0.0) continue
            out.add(WeightedEntry(k, w))
        }
        return out
    }
}
