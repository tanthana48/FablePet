package gg.tan.fablepet.gui

import org.bukkit.Material

data class GuiMenuTemplate(
    val id: String,
    val title: String,
    val size: Int,
    val filler: GuiItemTemplate?,
    val items: List<PlacedItem>
) {
    data class PlacedItem(
        val slot: Int,
        val item: GuiItemTemplate
    )
}

data class GuiItemTemplate(
    val material: Material,
    val customModelData: Int?,
    val name: String?,
    val lore: List<String>,
    val flags: List<String>,
    val fromCustomItemId: String?,
    val actionsLeft: List<GuiAction>,
    val actionsRight: List<GuiAction>
)
