package gg.tan.fablepet.items

import gg.tan.fablepet.config.ConfigService
import gg.tan.fablepet.core.FablePetKeys
import gg.tan.fablepet.mm.MiniMessageService
import net.kyori.adventure.text.Component
import org.bukkit.Material
import org.bukkit.configuration.ConfigurationSection
import org.bukkit.entity.Player
import org.bukkit.inventory.ItemFlag
import org.bukkit.inventory.ItemStack
import org.bukkit.inventory.meta.ItemMeta
import org.bukkit.persistence.PersistentDataType
import org.bukkit.plugin.java.JavaPlugin

class CustomItemService(
    private val plugin: JavaPlugin,
    private val keys: FablePetKeys,
    private val miniMessage: MiniMessageService,
    private val config: ConfigService
) {
    fun identifyId(item: ItemStack?): String? {
        if (item == null || item.type == Material.AIR) return null
        val meta = item.itemMeta ?: return null
        val pdc = meta.persistentDataContainer
        return pdc.get(keys.itemId, PersistentDataType.STRING)
    }

    fun isCustomItem(item: ItemStack?, id: String): Boolean {
        return identifyId(item) == id
    }

    fun create(id: String, placeholders: Map<String, String> = emptyMap(), pdcExtras: (ItemMeta) -> Unit = {}): ItemStack {
        val root = config.customItemsYml.getConfigurationSection("items")
            ?: error("custom_items.yml missing items section")
        val section = root.getConfigurationSection(id)
            ?: error("custom_items.yml missing item definition: $id")

        val materialName = section.getString("material") ?: "PAPER"
        val material = Material.matchMaterial(materialName)
            ?: error("custom_items.yml item=$id has invalid material: $materialName")

        val amount = section.getInt("amount", 1).coerceAtLeast(1)
        val item = ItemStack(material, amount)

        val meta = item.itemMeta ?: error("ItemMeta not supported for material: $material")
        applyDefinition(meta, id, section, placeholders)

        // Allow caller to add extra PDC data (egg_key, skill_key, etc)
        pdcExtras(meta)

        item.itemMeta = meta
        return item
    }

    fun giveOrDrop(player: Player, item: ItemStack) {
        val leftovers = player.inventory.addItem(item)
        if (leftovers.isNotEmpty()) {
            for ((_, stack) in leftovers) {
                player.world.dropItemNaturally(player.location, stack)
            }
        }
    }

    fun consumeHeldItem(player: Player, amount: Int = 1): Boolean {
        val hand = player.inventory.itemInMainHand
        if (hand.type == Material.AIR) return false
        if (hand.amount < amount) return false
        hand.amount = hand.amount - amount
        player.inventory.setItemInMainHand(if (hand.amount <= 0) ItemStack(Material.AIR) else hand)
        return true
    }

    fun ensurePdc(meta: ItemMeta, id: String) {
        meta.persistentDataContainer.set(keys.itemId, PersistentDataType.STRING, id)
    }

    private fun applyDefinition(meta: ItemMeta, id: String, section: ConfigurationSection, placeholders: Map<String, String>) {
        // Mark PDC id first (inventory-safe identity)
        ensurePdc(meta, id)

        val cmd = section.getInt("custom_model_data", 0)
        if (cmd > 0) meta.setCustomModelData(cmd)

        val name = section.getString("name")
        if (!name.isNullOrBlank()) meta.displayName(miniMessage.render(name, placeholders))

        val loreList = section.getStringList("lore")
        if (loreList.isNotEmpty()) {
            val lore: List<Component> = loreList.map { miniMessage.render(it, placeholders) }
            meta.lore(lore)
        }

        if (section.getBoolean("unbreakable", false)) meta.isUnbreakable = true

        val flags = section.getStringList("flags")
        for (flagName in flags) {
            runCatching { meta.addItemFlags(ItemFlag.valueOf(flagName)) }
                .onFailure { plugin.logger.warning("custom_items.yml item=$id invalid flag: $flagName") }
        }
    }
}
