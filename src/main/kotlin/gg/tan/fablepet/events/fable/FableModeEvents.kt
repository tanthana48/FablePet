package gg.tan.fablepet.events.fable

import org.bukkit.event.Event
import org.bukkit.event.HandlerList
import java.util.UUID

class FableResidentActivateEvent(val petId: UUID, val owner: UUID) : Event() {
    override fun getHandlers(): HandlerList = handlerList
    companion object { @JvmStatic val handlerList = HandlerList() }
}

class FableResidentDeactivateEvent(val petId: UUID, val owner: UUID) : Event() {
    override fun getHandlers(): HandlerList = handlerList
    companion object { @JvmStatic val handlerList = HandlerList() }
}

class FableCompanionSetEvent(val petId: UUID, val owner: UUID) : Event() {
    override fun getHandlers(): HandlerList = handlerList
    companion object { @JvmStatic val handlerList = HandlerList() }
}

class FableCompanionUnsetEvent(val petId: UUID, val owner: UUID) : Event() {
    override fun getHandlers(): HandlerList = handlerList
    companion object { @JvmStatic val handlerList = HandlerList() }
}
