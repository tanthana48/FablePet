package gg.tan.fablepet.pets.items

import gg.tan.fablepet.core.FablePetKeys
import gg.tan.fablepet.mm.MiniMessageService
import gg.tan.fablepet.pets.model.PetRecord
import gg.tan.fablepet.util.JsonUtil
import org.bukkit.Material
import org.bukkit.configuration.file.YamlConfiguration
import org.bukkit.inventory.ItemFlag
import org.bukkit.inventory.ItemStack
import org.bukkit.persistence.PersistentDataType
import org.bukkit.plugin.Plugin

class PetItemService(
    private val plugin: Plugin,
    private val keys: FablePetKeys,
    private val config: gg.tan.fablepet.config.ConfigService,
    private val miniMessage: MiniMessageService
) {
    private var speciesYml: YamlConfiguration? = null

    fun reload() {
        speciesYml = YamlConfiguration.loadConfiguration(config.file("species.yml"))
    }

    init {
        reload()
    }

    fun isPetItem(item: ItemStack?): Boolean {
        val meta = item?.itemMeta ?: return false
        val id = meta.persistentDataContainer.get(keys.itemId, PersistentDataType.STRING) ?: return false
        if (!id.startsWith("pet:")) return false
        return meta.persistentDataContainer.has(keys.petId, PersistentDataType.STRING)
    }

    fun getPetId(item: ItemStack): java.util.UUID? {
        val meta = item.itemMeta ?: return null
        val raw = meta.persistentDataContainer.get(keys.petId, PersistentDataType.STRING) ?: return null
        return runCatching { java.util.UUID.fromString(raw) }.getOrNull()
    }

    fun createPetItem(pet: PetRecord): ItemStack {
        val yml = speciesYml ?: YamlConfiguration.loadConfiguration(config.file("species.yml"))
        val sec = yml.getConfigurationSection("species.${pet.speciesId}.pet_item")
            ?: error("species.yml missing species.${pet.speciesId}.pet_item")

        val material = Material.matchMaterial(sec.getString("material") ?: "PAPER")
            ?: Material.PAPER
        val cmd = sec.getInt("custom_model_data", 0).let { if (it > 0) it else null }
        val flags = sec.getStringList("flags")

        val item = ItemStack(material, 1)
        val meta = item.itemMeta ?: return item

        meta.persistentDataContainer.set(keys.itemId, PersistentDataType.STRING, "pet:${pet.speciesId}")
        meta.persistentDataContainer.set(keys.petId, PersistentDataType.STRING, pet.petId.toString())
        cmd?.let { meta.setCustomModelData(it) }

        val statsMap = JsonUtil.parseSimpleFlatJsonObject(pet.statsJson)
        val statsLines = if (statsMap.isEmpty()) "" else statsMap.entries.joinToString(", ") { (k, v) -> "$k=$v" }

        val placeholders = buildMap {
            put("pet_id", pet.petId.toString())
            put("species", pet.speciesId)
            put("star", pet.star.toString())
            put("personality", pet.personalityId)

            put("level", (pet.level ?: 1).toString())
            put("exp", (pet.exp ?: 0L).toString())

            put("hunger", pet.hunger.toString())
            put("dirt", pet.dirt.toString())
            put("mood", pet.mood)
            put("energy", pet.energy.toString())

            put("utility_mountable", pet.utilityMountable.toString())
            put("utility_pickup", pet.utilityPickup.toString())
            put("skill_slots", pet.skillSlots.toString())

            put("registered", pet.registered.toString())

            put("stats_json", pet.statsJson ?: "{}")
            put("stats_lines", statsLines)

            // Also expose each stat as {stat_<id>}
            for ((k, v) in statsMap) {
                put("stat_$k", v)
            }
        }

        sec.getString("name")?.let { meta.displayName(miniMessage.render(it, placeholders)) }
        val lore = sec.getStringList("lore")
        if (lore.isNotEmpty()) meta.lore(lore.map { miniMessage.render(it, placeholders) })

        for (flag in flags) runCatching { meta.addItemFlags(ItemFlag.valueOf(flag)) }

        item.itemMeta = meta
        return item
    }
}
