package gg.tan.fablepet.events.fable

import org.bukkit.event.Event
import org.bukkit.event.HandlerList
import java.util.UUID

class FableEquipmentEquipEvent(val petId: UUID, val owner: UUID, val slotType: String, val equipKey: String) : Event() {
    override fun getHandlers(): HandlerList = handlerList
    companion object { @JvmStatic val handlerList = HandlerList() }
}

class FableEquipmentUnequipEvent(val petId: UUID, val owner: UUID, val slotType: String, val equipKey: String) : Event() {
    override fun getHandlers(): HandlerList = handlerList
    companion object { @JvmStatic val handlerList = HandlerList() }
}
