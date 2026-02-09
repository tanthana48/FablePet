package gg.tan.fablepet.gui.listeners

import gg.tan.fablepet.gui.FableGuiHolder
import gg.tan.fablepet.gui.GuiEngine
import gg.tan.fablepet.incubator.EggConfigService
import gg.tan.fablepet.incubator.IncubatorService
import gg.tan.fablepet.mm.MiniMessageService
import gg.tan.fablepet.pets.PetService
import gg.tan.fablepet.pets.items.PetItemService
import org.bukkit.Material
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.inventory.InventoryClickEvent
import org.bukkit.event.inventory.InventoryCloseEvent
import org.bukkit.event.inventory.InventoryCreativeEvent
import org.bukkit.event.inventory.InventoryDragEvent
import org.bukkit.inventory.ItemStack
import org.bukkit.plugin.Plugin

class GuiListener(
    private val plugin: Plugin,
    private val gui: GuiEngine,
    private val eggConfigService: EggConfigService,
    private val incubatorService: IncubatorService,
    private val petItemService: PetItemService,
    private val petService: PetService,
    private val miniMessage: MiniMessageService
) : Listener {

    private fun holder(e: org.bukkit.event.inventory.InventoryEvent): FableGuiHolder? {
        return e.view.topInventory.holder as? FableGuiHolder
    }

    private fun isInputSlot(menuId: String, rawSlot: Int): Boolean {
        // Global rule for now: our input slot is 13 for incubator and pet_register.
        return (menuId == "incubator" || menuId == "pet_register") && rawSlot == 13
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = false)
    fun onCreative(e: InventoryCreativeEvent) {
        // Prevent creative-mode bypass
        if (holder(e) != null) e.isCancelled = true
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = false)
    fun onDrag(e: InventoryDragEvent) {
        val h = holder(e) ?: return
        val player = e.whoClicked as? Player ?: return
        val session = h.session

        val topSize = e.view.topInventory.size
        val affectsTop = e.rawSlots.any { it < topSize }
        if (!affectsTop) return

        // Allow drag ONLY if it targets exactly the input slot (13) and the item is valid for that menu.
        val onlyInputSlot = e.rawSlots.all { it == 13 }
        if (!onlyInputSlot || !isInputSlot(session.menuId, 13)) {
            e.isCancelled = true
            return
        }

        val cursor = e.oldCursor?.takeIf { it.type != Material.AIR } ?: run {
            e.isCancelled = true
            return
        }

        when (session.menuId) {
            "incubator" -> {
                val eggKey = eggConfigService.resolveEggKey(cursor)
                if (eggKey == null || !eggConfigService.isEggItem(cursor)) {
                    e.isCancelled = true
                    miniMessage.send(player, "incubator_only_eggs")
                    return
                }
            }
            "pet_register" -> {
                if (!petItemService.isPetItem(cursor)) {
                    e.isCancelled = true
                    miniMessage.send(player, "pet_register_only_pet_items")
                    return
                }
            }
        }

        // We handle placement ourselves via click logic; cancel drag to avoid weird multi-slot behavior.
        e.isCancelled = true
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = false)
    fun onClick(e: InventoryClickEvent) {
        val player = e.whoClicked as? Player ?: return
        val h = holder(e) ?: return
        val session = h.session

        val topSize = e.view.topInventory.size
        val rawSlot = e.rawSlot
        val clickedTop = rawSlot in 0 until topSize

        // ALWAYS cancel to prevent item theft / shift-move / hotbar swaps etc.
        e.isCancelled = true

        // SHIFT-CLICK support: move from player inventory into input slot
        if (e.isShiftClick && !clickedTop) {
            val current = e.currentItem?.takeIf { it.type != Material.AIR } ?: return
            if (!isInputSlot(session.menuId, 13)) return

            val topInv = e.view.topInventory
            val target = topInv.getItem(13)
            if (target != null && target.type != Material.AIR) {
                // slot already occupied
                return
            }

            when (session.menuId) {
                "incubator" -> {
                    val eggKey = eggConfigService.resolveEggKey(current) ?: run {
                        miniMessage.send(player, "incubator_only_eggs")
                        return
                    }
                    if (!eggConfigService.isEggItem(current)) {
                        miniMessage.send(player, "incubator_only_eggs")
                        return
                    }

                    // Move ONE egg into slot 13
                    topInv.setItem(13, current.clone().apply { amount = 1 })
                    current.amount -= 1
                    e.currentItem = if (current.amount <= 0) ItemStack(Material.AIR) else current

                    val sid = session.sanctuaryId ?: return
                    incubatorService.setWaitConfirm(sid, eggKey)
                    miniMessage.send(player, "incubator_wait_confirm")
                    return
                }

                "pet_register" -> {
                    if (!petItemService.isPetItem(current)) {
                        miniMessage.send(player, "pet_register_only_pet_items")
                        return
                    }

                    topInv.setItem(13, current.clone().apply { amount = 1 })
                    current.amount -= 1
                    e.currentItem = if (current.amount <= 0) ItemStack(Material.AIR) else current

                    miniMessage.send(player, "pet_register_ready")
                    return
                }
            }
        }

        // Only handle top-inventory button/input clicks
        if (!clickedTop) return

        // INPUT SLOT click handling (cursor place/remove)
        if (isInputSlot(session.menuId, rawSlot)) {
            val cursorStack = e.cursor?.takeIf { it.type != Material.AIR }
            val currentStack = e.view.topInventory.getItem(rawSlot)?.takeIf { it.type != Material.AIR }

            // Place 1 from cursor -> slot
            if (currentStack == null && cursorStack != null) {
                when (session.menuId) {
                    "incubator" -> {
                        val eggKey = eggConfigService.resolveEggKey(cursorStack)
                        if (eggKey == null || !eggConfigService.isEggItem(cursorStack)) {
                            miniMessage.send(player, "incubator_only_eggs")
                            return
                        }

                        e.view.topInventory.setItem(rawSlot, cursorStack.clone().apply { amount = 1 })

                        val newCursorAmount = cursorStack.amount - 1
                        e.setCursor(
                            if (newCursorAmount <= 0) ItemStack(Material.AIR)
                            else cursorStack.clone().apply { amount = newCursorAmount }
                        )

                        val sid = session.sanctuaryId ?: return
                        incubatorService.setWaitConfirm(sid, eggKey)
                        miniMessage.send(player, "incubator_wait_confirm")
                        return
                    }

                    "pet_register" -> {
                        if (!petItemService.isPetItem(cursorStack)) {
                            miniMessage.send(player, "pet_register_only_pet_items")
                            return
                        }

                        e.view.topInventory.setItem(rawSlot, cursorStack.clone().apply { amount = 1 })

                        val newCursorAmount = cursorStack.amount - 1
                        e.setCursor(
                            if (newCursorAmount <= 0) ItemStack(Material.AIR)
                            else cursorStack.clone().apply { amount = newCursorAmount }
                        )

                        miniMessage.send(player, "pet_register_ready")
                        return
                    }
                }
            }

            // Remove from slot -> cursor (if cursor empty)
            if (cursorStack == null && currentStack != null) {
                e.setCursor(currentStack)
                e.view.topInventory.setItem(rawSlot, ItemStack(Material.AIR))

                // If incubator, cancel WAIT_CONFIRM state when removing egg
                if (session.menuId == "incubator") {
                    val sid = session.sanctuaryId ?: return
                    incubatorService.cancelWaitConfirm(sid)
                }
                return
            }

            return
        }

        // Normal GUI button click handling using holder session (authoritative)
        gui.handleClick(player, session, rawSlot, e.isRightClick)
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = false)
    fun onClose(e: InventoryCloseEvent) {
        val player = e.player as? Player ?: return
        if (e.inventory.holder is FableGuiHolder) {
            gui.clearSession(player.uniqueId)
        }
    }
}
