package gg.tan.fablepet.api.model

import java.util.UUID

data class ApiSanctuary(
    val sanctuaryId: Long,
    val owner: UUID,
    val level: Int,
    val removed: Boolean
)

data class ApiFable(
    val petId: UUID,
    val owner: UUID,
    val sanctuaryId: Long?,
    val speciesId: String,
    val star: Int,
    val status: String,
    val mode: String
)
