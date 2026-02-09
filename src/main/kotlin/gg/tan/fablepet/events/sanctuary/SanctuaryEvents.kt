package gg.tan.fablepet.events.sanctuary

import org.bukkit.event.Event
import org.bukkit.event.HandlerList
import java.util.UUID

class SanctuaryCreateEvent(val owner: UUID, val sanctuaryId: Long) : Event() {
    override fun getHandlers(): HandlerList = handlerList
    companion object { @JvmStatic val handlerList = HandlerList() }
}

class SanctuaryRemoveEvent(val owner: UUID, val sanctuaryId: Long) : Event() {
    override fun getHandlers(): HandlerList = handlerList
    companion object { @JvmStatic val handlerList = HandlerList() }
}

class SanctuaryLevelChangeEvent(val owner: UUID, val sanctuaryId: Long, val oldLevel: Int, val newLevel: Int) : Event() {
    override fun getHandlers(): HandlerList = handlerList
    companion object { @JvmStatic val handlerList = HandlerList() }
}
