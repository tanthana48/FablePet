package gg.tan.fablepet.events.incubator

import org.bukkit.event.Event
import org.bukkit.event.HandlerList

class EggIncubateStartEvent(val sanctuaryId: Long, val eggKey: String) : Event() {
    override fun getHandlers(): HandlerList = handlerList
    companion object { @JvmStatic val handlerList = HandlerList() }
}

class EggIncubateFinishEvent(val sanctuaryId: Long, val eggKey: String) : Event() {
    override fun getHandlers(): HandlerList = handlerList
    companion object { @JvmStatic val handlerList = HandlerList() }
}

class EggCollectEvent(val sanctuaryId: Long, val eggKey: String, val petId: java.util.UUID) : Event() {
    override fun getHandlers(): HandlerList = handlerList
    companion object { @JvmStatic val handlerList = HandlerList() }
}
