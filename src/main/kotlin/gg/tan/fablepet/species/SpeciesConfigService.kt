package gg.tan.fablepet.pets.species

import gg.tan.fablepet.util.WeightedEntry
import org.bukkit.configuration.ConfigurationSection
import org.bukkit.configuration.file.YamlConfiguration
import org.bukkit.plugin.Plugin
import kotlin.math.roundToInt

class SpeciesConfigService(
    private val plugin: Plugin,
    private val config: gg.tan.fablepet.config.ConfigService
) {
    private var cache: Map<String, SpeciesConfig> = emptyMap()

    fun reload() {
        val yml = YamlConfiguration.loadConfiguration(config.file("species.yml"))
        val root = yml.getConfigurationSection("species") ?: run {
            cache = emptyMap()
            return
        }

        val out = HashMap<String, SpeciesConfig>()
        for (speciesId in root.getKeys(false)) {
            val sec = root.getConfigurationSection(speciesId) ?: continue
            out[speciesId] = parseSpecies(speciesId, sec)
        }
        cache = out
    }

    init {
        reload()
    }

    fun get(speciesId: String): SpeciesConfig? = cache[speciesId]

    private fun parseSpecies(speciesId: String, sec: ConfigurationSection): SpeciesConfig {
        val starPoolSec = sec.getConfigurationSection("star_pool")
            ?: error("species.yml species=$speciesId missing star_pool")
        val starPool = starPoolSec.getKeys(false).mapNotNull { starStr ->
            val star = starStr.toIntOrNull() ?: return@mapNotNull null
            val w = starPoolSec.getDouble(starStr, 0.0)
            if (w <= 0.0) null else WeightedEntry(star, w)
        }
        require(starPool.isNotEmpty()) { "species.yml species=$speciesId star_pool empty" }

        val persSec = sec.getConfigurationSection("personality_pool")
            ?: error("species.yml species=$speciesId missing personality_pool")
        val personalityPool = persSec.getKeys(false).mapNotNull { k ->
            val w = persSec.getDouble(k, 0.0)
            if (w <= 0.0) null else WeightedEntry(k, w)
        }
        require(personalityPool.isNotEmpty()) { "species.yml species=$speciesId personality_pool empty" }

        val utilityMode = UtilityRollMode.parse(sec.getString("utility_roll.mode"))
        val mountChance = sec.getDouble("utility_roll.mountable_chance", 0.0)
        val pickupChance = sec.getDouble("utility_roll.pickup_chance", 0.0)

        val slotsSec = sec.getConfigurationSection("skill_slots_by_star")
            ?: error("species.yml species=$speciesId missing skill_slots_by_star")
        val slotsByStar = slotsSec.getKeys(false).associate { k ->
            val star = k.toIntOrNull() ?: error("species.yml species=$speciesId invalid skill_slots_by_star key: $k")
            val v = slotsSec.getInt(k)
            star to v
        }

        val statsRoot = sec.getConfigurationSection("stats_by_star")
            ?: error("species.yml species=$speciesId missing stats_by_star")
        val statsByStar = HashMap<Int, Map<String, StatRange>>()
        for (starKey in statsRoot.getKeys(false)) {
            val star = starKey.toIntOrNull() ?: continue
            val sSec = statsRoot.getConfigurationSection(starKey) ?: continue
            val statMap = HashMap<String, StatRange>()
            for (statId in sSec.getKeys(false)) {
                val rangeStr = sSec.getString(statId) ?: continue
                val parts = rangeStr.split("..", limit = 2)
                require(parts.size == 2) { "species.yml species=$speciesId stats_by_star.$starKey.$statId must be 'min..max'" }
                val min = parts[0].trim().toInt()
                val max = parts[1].trim().toInt()
                statMap[statId] = StatRange(min, max)
            }
            statsByStar[star] = statMap
        }

        return SpeciesConfig(
            speciesId = speciesId,
            starPool = starPool,
            personalityPool = personalityPool,
            utilityMode = utilityMode,
            utilityIndependentChanceMountable = mountChance,
            utilityIndependentChancePickup = pickupChance,
            skillSlotsByStar = slotsByStar,
            statsByStar = statsByStar
        )
    }
}
