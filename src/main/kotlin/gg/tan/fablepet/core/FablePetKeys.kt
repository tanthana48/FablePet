package gg.tan.fablepet.core

import org.bukkit.NamespacedKey
import org.bukkit.plugin.Plugin

class FablePetKeys(plugin: Plugin) {
    val itemId = NamespacedKey(plugin, "item_id")
    val eggKey = NamespacedKey(plugin, "egg_key")
    val skillKey = NamespacedKey(plugin, "skill_key")
    val skillStar = NamespacedKey(plugin, "skill_star")
    val equipKey = NamespacedKey(plugin, "equip_key")
    val equipType = NamespacedKey(plugin, "equip_type")
    val sanctuaryLevel = NamespacedKey(plugin, "sanctuary_level")

    val petId = NamespacedKey(plugin, "pet_id")
    val petEntityPetId = NamespacedKey(plugin, "pet_entity_pet_id")

    val sanctuaryId = NamespacedKey(plugin, "sanctuary_id")
}
