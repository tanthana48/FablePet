package gg.tan.fablepet.api

import gg.tan.fablepet.api.model.ApiFable
import gg.tan.fablepet.api.model.ApiSanctuary
import java.util.UUID

interface FablePetApi {
    fun getSanctuary(owner: UUID): ApiSanctuary?
    fun getFables(owner: UUID): List<ApiFable>

    fun setCompanion(owner: UUID, petId: UUID): Boolean
    fun unsetCompanion(owner: UUID): Boolean

    fun activateResident(owner: UUID, petId: UUID): Boolean
    fun deactivateResident(owner: UUID, petId: UUID): Boolean

    fun forceRevive(petId: UUID): Boolean
    fun forceKill(petId: UUID): Boolean
}
