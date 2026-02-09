package gg.tan.fablepet.events.fable

import org.bukkit.event.Event
import org.bukkit.event.HandlerList
import java.util.UUID

class FableSkillInstallEvent(val petId: UUID, val owner: UUID, val slotIndex: Int, val skillId: String) : Event() {
    override fun getHandlers(): HandlerList = handlerList
    companion object { @JvmStatic val handlerList = HandlerList() }
}

class FableSkillRemoveEvent(val petId: UUID, val owner: UUID, val slotIndex: Int, val skillId: String) : Event() {
    override fun getHandlers(): HandlerList = handlerList
    companion object { @JvmStatic val handlerList = HandlerList() }
}

class FableSkillCastEvent(val petId: UUID, val owner: UUID, val skillId: String) : Event() {
    override fun getHandlers(): HandlerList = handlerList
    companion object { @JvmStatic val handlerList = HandlerList() }
}
