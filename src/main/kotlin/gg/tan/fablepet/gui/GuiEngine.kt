package gg.tan.fablepet.gui

import gg.tan.fablepet.companion.CompanionService
import gg.tan.fablepet.core.FablePetKeys
import gg.tan.fablepet.incubator.IncubatorService
import gg.tan.fablepet.items.CustomItemService
import gg.tan.fablepet.mm.MiniMessageService
import gg.tan.fablepet.pets.PetService
import gg.tan.fablepet.pets.items.PetItemService
import gg.tan.fablepet.residents.ResidentService
import gg.tan.fablepet.sanctuary.SanctuaryService
import org.bukkit.Bukkit
import org.bukkit.Material
import org.bukkit.inventory.ItemStack
import org.bukkit.configuration.ConfigurationSection
import org.bukkit.entity.Player
import org.bukkit.inventory.Inventory
import org.bukkit.inventory.ItemFlag
import org.bukkit.inventory.meta.ItemMeta
import org.bukkit.persistence.PersistentDataType
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

class GuiEngine(
    private val plugin: org.bukkit.plugin.Plugin,
    private val miniMessage: MiniMessageService,
    private val config: gg.tan.fablepet.config.ConfigService,
    private val customItems: CustomItemService,
    private val keys: FablePetKeys,
    private val sanctuaryService: SanctuaryService,
    private val incubatorService: IncubatorService,
    private val petService: PetService,
    private val petItemService: PetItemService,
    private val residentService: ResidentService,
    private val companionService: CompanionService
) {
    private val templates: MutableMap<String, GuiMenuTemplate> = ConcurrentHashMap()
    private val sessions: MutableMap<UUID, GuiSession> = ConcurrentHashMap()

    fun reload() {
        templates.clear()
        templates.putAll(loadTemplates())
    }

    init {
        reload()
    }

    fun open(player: Player, menuId: String, session: GuiSession) {
        val t = templates[menuId] ?: run {
            plugin.logger.warning("GUI menu not found: $menuId")
            return
        }

        val effectiveSession = session.copy(menuId = menuId)
        val holder = FableGuiHolder(effectiveSession)

        val inv = Bukkit.createInventory(
            holder,
            t.size,
            miniMessage.render(resolvePlaceholders(t.title, effectiveSession))
        )
        holder.setInventory(inv)

        applyTemplate(inv, t, effectiveSession, player)

        sessions[player.uniqueId] = effectiveSession
        player.openInventory(inv)
    }

    fun session(playerId: UUID): GuiSession? = sessions[playerId]
    fun clearSession(playerId: UUID) { sessions.remove(playerId) }
    fun menuTemplate(menuId: String): GuiMenuTemplate? = templates[menuId]

    fun handleClick(player: Player, clickedSlot: Int, rightClick: Boolean) {
        val session = sessions[player.uniqueId] ?: return
        handleClick(player, session, clickedSlot, rightClick)
    }

    fun handleClick(player: Player, session: GuiSession, clickedSlot: Int, rightClick: Boolean) {
        val template = templates[session.menuId] ?: return

        if (session.menuId == "pet_list") {
            val dynSlots = config.guiYml.getIntegerList("menus.pet_list.dynamic.pet_slots")
            if (dynSlots.contains(clickedSlot)) {
                val petId = petIdFromIcon(player.openInventory.topInventory.getItem(clickedSlot))
                if (petId != null) open(player, "pet_detail", session.copy(menuId = "pet_detail", petId = petId))
                return
            }
        }

        val placed = template.items.firstOrNull { it.slot == clickedSlot } ?: return
        val actions = if (rightClick) placed.item.actionsRight else placed.item.actionsLeft
        for (action in actions) runAction(player, action, session)
    }

    private fun runAction(player: Player, action: GuiAction, session: GuiSession) {
        when (action) {
            is GuiAction.Close -> player.closeInventory()
            is GuiAction.Open -> {
                if (action.menuId.isBlank()) return
                open(player, action.menuId, session.copy(menuId = action.menuId))
            }
            is GuiAction.Message -> if (action.messageKey.isNotBlank()) miniMessage.send(player, action.messageKey)

            GuiAction.SanctuaryRemoveRequest -> open(player, "sanctuary_remove_confirm", session.copy(menuId = "sanctuary_remove_confirm"))
            GuiAction.SanctuaryRemoveCancel -> open(player, "sanctuary_main", session.copy(menuId = "sanctuary_main"))
            GuiAction.SanctuaryRemoveConfirm -> {
                if (session.readonly) { miniMessage.send(player, "sanctuary_readonly"); return }
                val sid = session.sanctuaryId ?: run { miniMessage.send(player, "sanctuary_remove_failed"); return }
                if (sanctuaryService.removeSanctuaryById(player, sid)) player.closeInventory() else miniMessage.send(player, "sanctuary_remove_failed")
            }

            GuiAction.IncubatorConfirm -> {
                val sid = session.sanctuaryId ?: return
                if (session.readonly) { miniMessage.send(player, "sanctuary_readonly"); return }
                if (incubatorService.confirmStart(sid)) {
                    miniMessage.send(player, "incubator_started")
                    open(player, "incubator", session.copy(menuId = "incubator"))
                } else miniMessage.send(player, "incubator_confirm_failed")
            }

            GuiAction.IncubatorCancel -> {
                val sid = session.sanctuaryId ?: return
                if (session.readonly) { miniMessage.send(player, "sanctuary_readonly"); return }
                if (incubatorService.cancelWaitConfirm(sid)) {
                    miniMessage.send(player, "incubator_canceled")
                    open(player, "incubator", session.copy(menuId = "incubator"))
                } else miniMessage.send(player, "incubator_cancel_failed")
            }

            GuiAction.IncubatorCollect -> {
                val sid = session.sanctuaryId ?: return
                if (session.readonly) { miniMessage.send(player, "sanctuary_readonly"); return }
                val petId = incubatorService.collect(player, sid)
                if (petId != null) {
                    miniMessage.send(player, "incubator_collected_pet_item")
                    open(player, "pet_register", session.copy(menuId = "pet_register"))
                } else miniMessage.send(player, "incubator_collect_failed")
            }

            GuiAction.PetRegister -> {
                val sid = session.sanctuaryId ?: run { miniMessage.send(player, "pet_register_need_sanctuary"); return }
                val inv = player.openInventory.topInventory
                val item = inv.getItem(13) ?: run { miniMessage.send(player, "pet_register_no_item"); return }
                if (!petItemService.isPetItem(item)) { miniMessage.send(player, "pet_register_only_pet_items"); return }
                val petId = petItemService.getPetId(item) ?: run { miniMessage.send(player, "pet_register_invalid_item"); return }

                val ok = petService.register(petId, player.uniqueId, sid)
                if (!ok) {
                    miniMessage.send(player, "pet_register_failed")
                    return
                }

                inv.setItem(13, ItemStack(Material.AIR))
                miniMessage.send(player, "pet_registered")
                open(player, "pet_list", session.copy(menuId = "pet_list"))
            }

            GuiAction.PetUnregister -> {
                val petId = session.petId ?: run { miniMessage.send(player, "pet_unreg_failed"); return }
                val tokenId = "pet_unregister_token"
                val hasToken = player.inventory.contents.any { it != null && customItems.isCustomItem(it, tokenId) }
                if (!hasToken) {
                    miniMessage.send(player, "pet_unreg_need_token")
                    return
                }

                val ok = petService.unregister(petId, player.uniqueId)
                if (!ok) {
                    miniMessage.send(player, "pet_unreg_failed")
                    return
                }

                // consume 1 token
                for (i in 0 until player.inventory.size) {
                    val it = player.inventory.getItem(i) ?: continue
                    if (customItems.isCustomItem(it, tokenId)) {
                        it.amount = it.amount - 1
                        player.inventory.setItem(i, if (it.amount <= 0) ItemStack(Material.AIR) else it)
                        break
                    }
                }

                val pet = petService.getPet(petId) ?: run { miniMessage.send(player, "pet_unreg_failed"); return }
                val petItem = petItemService.createPetItem(pet)
                customItems.giveOrDrop(player, petItem)

                miniMessage.send(player, "pet_unregistered")
                open(player, "pet_register", session.copy(menuId = "pet_register", petId = null))
            }

            GuiAction.PetActivateResident -> {
                val sid = session.sanctuaryId ?: run { miniMessage.send(player, "pet_need_sanctuary_context"); return }
                val pid = session.petId ?: return
                if (residentService.activate(player.uniqueId, sid, pid)) {
                    miniMessage.send(player, "pet_resident_activated")
                    open(player, "pet_detail", session.copy(menuId = "pet_detail"))
                } else miniMessage.send(player, "pet_resident_activate_failed")
            }

            GuiAction.PetDeactivateResident -> {
                val sid = session.sanctuaryId ?: run { miniMessage.send(player, "pet_need_sanctuary_context"); return }
                val pid = session.petId ?: return
                if (residentService.deactivate(player.uniqueId, sid, pid)) {
                    miniMessage.send(player, "pet_resident_deactivated")
                    open(player, "pet_detail", session.copy(menuId = "pet_detail"))
                } else miniMessage.send(player, "pet_resident_deactivate_failed")
            }

            GuiAction.PetSetCompanion -> {
                val pid = session.petId ?: return
                val ok = companionService.setCompanion(player, pid)
                if (ok) {
                    miniMessage.send(player, "pet_companion_set")
                    open(player, "pet_detail", session.copy(menuId = "pet_detail"))
                } else miniMessage.send(player, "pet_companion_set_failed")
            }

            GuiAction.PetUnsetCompanion -> {
                val ok = companionService.unsetCompanion(player)
                if (ok) {
                    miniMessage.send(player, "pet_companion_unset")
                    open(player, "pet_detail", session.copy(menuId = "pet_detail"))
                } else miniMessage.send(player, "pet_companion_unset_failed")
            }
        }
    }

    private fun applyTemplate(inv: Inventory, template: GuiMenuTemplate, session: GuiSession, viewer: Player) {
        inv.clear()

        template.filler?.let { filler ->
            val item = buildItem(filler, session)
            for (i in 0 until inv.size) inv.setItem(i, item)
        }

        for (p in template.items) {
            if (p.slot < 0 || p.slot >= inv.size) continue
            inv.setItem(p.slot, buildItem(p.item, session))
        }

        // Force input slot empty for menus that accept items
        if (session.menuId == "incubator" || session.menuId == "pet_register") {
            inv.setItem(13, ItemStack(Material.AIR))
        }

        when (session.menuId) {
            "pet_list" -> fillPetList(inv, viewer)
            "pet_detail" -> fillPetDetail(inv, session.petId)
        }
    }

    private fun fillPetList(inv: Inventory, viewer: Player) {
        val slots = config.guiYml.getIntegerList("menus.pet_list.dynamic.pet_slots")
        val pets = petService.listOwnerPets(viewer.uniqueId, limit = slots.size, offset = 0)

        for ((i, slot) in slots.withIndex()) {
            val pet = pets.getOrNull(i)
            if (pet == null) {
                inv.setItem(slot, ItemStack(Material.GRAY_DYE).apply {
                    itemMeta = itemMeta?.also { it.displayName(miniMessage.render("<dark_gray>Empty</dark_gray>")) }
                })
                continue
            }

            val icon = ItemStack(Material.NAME_TAG, 1)
            val meta = icon.itemMeta!!
            meta.displayName(miniMessage.render("<yellow>⭐${pet.star}</yellow> <white>${pet.speciesId}</white>"))
            meta.lore(
                listOf(
                    miniMessage.render("<gray>Pet ID:</gray> <white>${pet.petId}</white>"),
                    miniMessage.render("<gray>Mode:</gray> <white>${pet.mode}</white>"),
                    miniMessage.render("<gray>Hunger:</gray> <white>${pet.hunger}</white> <gray>Dirt:</gray> <white>${pet.dirt}</white> <gray>Energy:</gray> <white>${pet.energy}</white>"),
                    miniMessage.render("<gray>Energy:</gray> <white>${pet.energy}</white> <gray>Depleted:</gray> <white>${pet.energyDepleted}</white>")
                )
            )
            meta.persistentDataContainer.set(keys.petId, PersistentDataType.STRING, pet.petId.toString())
            icon.itemMeta = meta
            inv.setItem(slot, icon)
        }
    }

    private fun fillPetDetail(inv: Inventory, petId: UUID?) {
        val slot = config.guiYml.getInt("menus.pet_detail.dynamic.info_slot", 13)
        if (petId == null) return
        val pet = petService.getPet(petId) ?: return

        val icon = ItemStack(Material.BOOK, 1)
        val meta = icon.itemMeta!!
        meta.displayName(miniMessage.render("<aqua><bold>Fable Detail</bold></aqua>"))
        meta.lore(
            listOf(
                miniMessage.render("<gray>ID:</gray> <white>${pet.petId}</white>"),
                miniMessage.render("<gray>Species:</gray> <white>${pet.speciesId}</white> <gray>Star:</gray> <yellow>⭐${pet.star}</yellow>"),
                miniMessage.render("<gray>Personality:</gray> <white>${pet.personalityId}</white>"),
                miniMessage.render("<gray>Skill slots:</gray> <white>${pet.skillSlots}</white>"),
                miniMessage.render("<gray>Hunger:</gray> <white>${pet.hunger}</white> <gray>Dirt:</gray> <white>${pet.dirt}</white> <gray>Energy:</gray> <white>${pet.energy}</white>"),
                miniMessage.render("<gray>Mood:</gray> <white>${pet.mood}</white>"),
                miniMessage.render("<gray>Stats:</gray> <white>${pet.statsJson ?: "{}"}</white>"),
                miniMessage.render("<gray>Energy:</gray> <white>${pet.energy}</white> <gray>Depleted:</gray> <white>${pet.energyDepleted}</white>")
            )
        )
        icon.itemMeta = meta
        if (slot in 0 until inv.size) inv.setItem(slot, icon)
    }

    private fun petIdFromIcon(item: ItemStack?): UUID? {
        val meta = item?.itemMeta ?: return null
        val raw = meta.persistentDataContainer.get(keys.petId, PersistentDataType.STRING) ?: return null
        return runCatching { UUID.fromString(raw) }.getOrNull()
    }

    private fun buildItem(t: GuiItemTemplate, session: GuiSession): ItemStack {
        if (!t.fromCustomItemId.isNullOrBlank()) {
            val item = customItems.create(t.fromCustomItemId)
            val meta = item.itemMeta
            if (meta != null) {
                applyOverrides(meta, t, session)
                item.itemMeta = meta
            }
            return item
        }

        val item = ItemStack(t.material, 1)
        val meta = item.itemMeta
        if (meta != null) {
            applyOverrides(meta, t, session)
            item.itemMeta = meta
        }
        return item
    }

    private fun applyOverrides(meta: ItemMeta, t: GuiItemTemplate, session: GuiSession) {
        t.customModelData?.let { meta.setCustomModelData(it) }
        t.name?.let { meta.displayName(miniMessage.render(resolvePlaceholders(it, session))) }
        if (t.lore.isNotEmpty()) meta.lore(t.lore.map { miniMessage.render(resolvePlaceholders(it, session)) })
        for (flag in t.flags) runCatching { meta.addItemFlags(ItemFlag.valueOf(flag)) }
    }

    private fun resolvePlaceholders(raw: String, session: GuiSession): String {
        val level = session.sanctuaryId?.let { sanctuaryService.getSanctuaryLevel(it) } ?: 0
        return raw.replace("{level}", level.toString())
    }

    private fun loadTemplates(): Map<String, GuiMenuTemplate> {
        val menus = config.guiYml.getConfigurationSection("menus") ?: return emptyMap()
        val out = HashMap<String, GuiMenuTemplate>()

        for (menuId in menus.getKeys(false)) {
            val sec = menus.getConfigurationSection(menuId) ?: continue
            val title = sec.getString("title") ?: "<gray>Menu</gray>"
            val size = sec.getInt("size", 27).coerceIn(9, 54)
            val filler = sec.getConfigurationSection("filler")?.let { parseItemTemplate(it) }

            val itemsSection = sec.getConfigurationSection("items")
            val placed = ArrayList<GuiMenuTemplate.PlacedItem>()
            if (itemsSection != null) {
                for (key in itemsSection.getKeys(false)) {
                    val iSec = itemsSection.getConfigurationSection(key) ?: continue
                    val slot = iSec.getInt("slot", -1)
                    if (slot < 0) continue
                    val itemTemplate = parseItemTemplate(iSec) ?: continue
                    placed.add(GuiMenuTemplate.PlacedItem(slot, itemTemplate))
                }
            }

            out[menuId] = GuiMenuTemplate(menuId, title, size, filler, placed)
        }

        return out
    }

    private fun parseItemTemplate(sec: ConfigurationSection): GuiItemTemplate? {
        val fromCustom = sec.getString("custom_item_id")?.trim()
        val material = sec.getString("material")?.let { Material.matchMaterial(it) } ?: Material.PAPER
        val cmd = sec.getInt("custom_model_data", 0).let { if (it > 0) it else null }
        val name = sec.getString("name")
        val lore = sec.getStringList("lore")
        val flags = sec.getStringList("flags")

        fun parseActions(path: String): List<GuiAction> {
            val raw = sec.getStringList(path)
            return raw.mapNotNull { GuiAction.parse(it) }
        }

        return GuiItemTemplate(
            material = material,
            customModelData = cmd,
            name = name,
            lore = lore,
            flags = flags,
            fromCustomItemId = fromCustom,
            actionsLeft = parseActions("actions.left"),
            actionsRight = parseActions("actions.right")
        )
    }
}
