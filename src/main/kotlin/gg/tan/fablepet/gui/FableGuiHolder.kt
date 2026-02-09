package gg.tan.fablepet.gui

import org.bukkit.inventory.Inventory
import org.bukkit.inventory.InventoryHolder

class FableGuiHolder(
    val session: GuiSession
) : InventoryHolder {

    private lateinit var backingInventory: Inventory

    fun setInventory(inv: Inventory) {
        backingInventory = inv
    }

    override fun getInventory(): Inventory = backingInventory
}
