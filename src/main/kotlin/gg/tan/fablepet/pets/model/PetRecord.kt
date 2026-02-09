package gg.tan.fablepet.pets.model

import gg.tan.fablepet.pets.PetMode
import gg.tan.fablepet.pets.PetStatus
import java.time.Instant
import java.util.UUID

data class PetRecord(
    val petId: UUID,
    val owner: UUID?,              // nullable (ownerless when unregistered)
    val registered: Boolean,

    val sanctuaryId: Long?,
    val speciesId: String,
    val star: Int,
    val personalityId: String,
    val utilityMountable: Boolean,
    val utilityPickup: Boolean,
    val skillSlots: Int,

    val level: Int?,
    val exp: Long?,

    val status: PetStatus,
    val mode: PetMode,
    val hunger: Int,
    val dirt: Int,
    val mood: String,
    val energy: Int,
    val energyDepleted: Boolean,

    val lastDecayAt: Instant?,
    val createdAt: Instant,
    val updatedAt: Instant,
    val statsJson: String?
)
