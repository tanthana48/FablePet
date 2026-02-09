package gg.tan.fablepet.hologram

import gg.tan.fablepet.mm.MiniMessageService
import org.bukkit.Bukkit
import org.bukkit.Location
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.pow

class TextDisplayHologram(
    private val miniMessage: MiniMessageService,
    private val anchorEntityUuid: UUID,
    private val heightOffset: Double,
    private val range: Double,
    private val textSupplier: () -> String
) {
    private data class ViewState(val entityId: Int)

    private val viewers: MutableMap<UUID, ViewState> = ConcurrentHashMap()

    fun tick() {
        val anchor = findAnchorLocation() ?: run {
            // anchor missing -> destroy all client holograms
            destroyAll()
            return
        }

        val world = anchor.world ?: return
        val rangeSq = range.pow(2)

        val holoLoc = anchor.clone().add(0.0, heightOffset, 0.0)
        val textComponent = miniMessage.render(textSupplier.invoke())

        for (p in world.players) {
            if (!p.isOnline) continue
            val shouldSee = p.location.distanceSquared(anchor) <= rangeSq

            val current = viewers[p.uniqueId]
            if (shouldSee && current == null) {
                val eid = PacketEventsUtil.randomEntityId()
                PacketEventsUtil.spawnTextDisplay(p, eid, holoLoc)
                PacketEventsUtil.updateTextDisplayMetadata(p, eid, textComponent)
                viewers[p.uniqueId] = ViewState(eid)
            } else if (!shouldSee && current != null) {
                PacketEventsUtil.destroy(p, current.entityId)
                viewers.remove(p.uniqueId)
            } else if (shouldSee && current != null) {
                // Minimal updates only (no rotate/teleport) to avoid strict metadata/version issues.
                PacketEventsUtil.updateTextDisplayMetadata(p, current.entityId, textComponent)
            }
        }
    }

    fun destroyAll() {
        for ((viewerId, state) in viewers) {
            val p = Bukkit.getPlayer(viewerId) ?: continue
            PacketEventsUtil.destroy(p, state.entityId)
        }
        viewers.clear()
    }

    private fun findAnchorLocation(): Location? {
        for (w in Bukkit.getWorlds()) {
            val e = w.getEntity(anchorEntityUuid)
            if (e != null) return e.location
        }
        return null
    }
}
