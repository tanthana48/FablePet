package gg.tan.fablepet.sanctuary

import org.bukkit.Bukkit
import org.bukkit.Location
import java.time.Instant
import java.util.UUID

data class SanctuaryRecord(
    val sanctuaryId: Long,
    val owner: UUID,
    val world: String,
    val x: Double,
    val y: Double,
    val z: Double,
    val yaw: Float,
    val pitch: Float,
    val level: Int,
    val entityUuid: UUID?,
    val removedAt: Instant?,
    val createdAt: Instant,
    val updatedAt: Instant
) {
    fun toLocation(): Location? {
        val w = Bukkit.getWorld(world) ?: return null
        return Location(w, x, y, z, yaw, pitch)
    }

    fun isRemoved(): Boolean = removedAt != null
}
