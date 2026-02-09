package gg.tan.fablepet.incubator

import java.time.Instant
import java.util.UUID

data class IncubatorRecord(
    val sanctuaryId: Long,
    val state: IncubatorState,
    val eggKey: String?,
    val startTime: Instant?,
    val endTime: Instant?,
    val eggEntityUuid: UUID?,
    val eggMythicIdUsed: String?,
    val updatedAt: Instant
)
