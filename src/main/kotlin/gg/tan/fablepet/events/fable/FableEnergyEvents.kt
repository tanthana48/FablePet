package gg.tan.fablepet.events.fable

import org.bukkit.event.Event
import org.bukkit.event.HandlerList
import java.util.UUID

class FableEnergyDepletedEvent(val petId: UUID, val owner: UUID) : Event() {
    override fun getHandlers(): HandlerList = handlerList
    companion object { @JvmStatic val handlerList = HandlerList() }
}

class FableEnergyRecoveredEvent(val petId: UUID, val owner: UUID) : Event() {
    override fun getHandlers(): HandlerList = handlerList
    companion object { @JvmStatic val handlerList = HandlerList() }
}
