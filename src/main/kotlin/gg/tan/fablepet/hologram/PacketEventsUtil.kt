package gg.tan.fablepet.hologram

import com.github.retrooper.packetevents.PacketEvents
import com.github.retrooper.packetevents.protocol.entity.data.EntityData
import com.github.retrooper.packetevents.protocol.entity.data.EntityDataTypes
import com.github.retrooper.packetevents.protocol.entity.type.EntityTypes
import com.github.retrooper.packetevents.util.Vector3d
import com.github.retrooper.packetevents.wrapper.PacketWrapper
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerDestroyEntities
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerEntityMetadata
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerSpawnEntity
import net.kyori.adventure.text.serializer.gson.GsonComponentSerializer
import org.bukkit.Location
import org.bukkit.entity.Player
import java.util.Optional
import java.util.concurrent.ThreadLocalRandom

object PacketEventsUtil {

    fun send(player: Player, wrapper: PacketWrapper<*>) {
        PacketEvents.getAPI().playerManager.sendPacket(player, wrapper)
    }

    fun randomEntityId(): Int {
        // Best-effort: pick a high range to reduce collision risk.
        return ThreadLocalRandom.current().nextInt(2_000_000, 2_100_000)
    }

    fun spawnTextDisplay(player: Player, entityId: Int, loc: Location) {
        val spawn = WrapperPlayServerSpawnEntity(
            entityId,
            Optional.of(java.util.UUID.randomUUID()),
            EntityTypes.TEXT_DISPLAY,
            Vector3d(loc.x, loc.y, loc.z),
            loc.pitch,
            loc.yaw,
            0f,
            0,
            Optional.of(Vector3d(0.0, 0.0, 0.0))
        )
        send(player, spawn)
    }

    fun destroy(player: Player, entityId: Int) {
        send(player, WrapperPlayServerDestroyEntities(entityId))
    }

    /**
     * Minimal + less version-brittle metadata:
     * - index 0: entity flags
     * - index 23: Text Display text component (PacketEvents COMPONENT expects JSON)
     *
     * If you want billboard / background / opacity, add those carefully behind config.
     */
    fun updateTextDisplayMetadata(player: Player, entityId: Int, component: net.kyori.adventure.text.Component) {
        val json = GsonComponentSerializer.gson().serialize(component)
        val data: MutableList<EntityData<*>> = ArrayList()

        data.add(EntityData(0, EntityDataTypes.BYTE, 0.toByte()))
        data.add(EntityData(23, EntityDataTypes.COMPONENT, json))

        send(player, WrapperPlayServerEntityMetadata(entityId, data))
    }
}