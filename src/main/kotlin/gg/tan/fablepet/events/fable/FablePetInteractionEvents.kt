package gg.tan.fablepet.events.fable

import org.bukkit.event.Event
import org.bukkit.event.HandlerList
import java.util.UUID

class FableFeedEvent(val petId: UUID, val owner: UUID, val itemId: String) : Event() {
    override fun getHandlers(): HandlerList = handlerList
    companion object { @JvmStatic val handlerList = HandlerList() }
}

class FableGroomEvent(val petId: UUID, val owner: UUID, val itemId: String) : Event() {
    override fun getHandlers(): HandlerList = handlerList
    companion object { @JvmStatic val handlerList = HandlerList() }
}

class FableMoodChangeEvent(val petId: UUID, val owner: UUID, val oldMood: String, val newMood: String) : Event() {
    override fun getHandlers(): HandlerList = handlerList
    companion object { @JvmStatic val handlerList = HandlerList() }
}
