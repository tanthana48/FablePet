package gg.tan.fablepet.residents

import gg.tan.fablepet.events.EventBus
import gg.tan.fablepet.events.fable.FableResidentActivateEvent
import gg.tan.fablepet.events.fable.FableResidentDeactivateEvent
import gg.tan.fablepet.pets.PetMode
import gg.tan.fablepet.pets.PetService
import gg.tan.fablepet.sanctuary.SanctuaryService
import org.bukkit.plugin.Plugin
import java.util.UUID

class ResidentService(
    private val plugin: Plugin,
    private val config: gg.tan.fablepet.config.ConfigService,
    private val sanctuaryService: SanctuaryService,
    private val petService: PetService,
    private val activeRepo: ActiveResidentRepository
) {
    fun capForSanctuaryLevel(level: Int): Int {
        val sec = config.configYml.getConfigurationSection("sanctuary.level_caps.active_residents")
        if (sec == null) return 0
        return sec.getInt(level.toString(), 0)
    }

    fun activate(owner: UUID, sanctuaryId: Long, petId: UUID): Boolean {
        val pet = petService.getPet(petId) ?: return false
        if (pet.owner != owner) return false
        if (!pet.registered) return false
        if (pet.mode == PetMode.COMPANION) return false

        val level = sanctuaryService.getSanctuaryLevel(sanctuaryId)
        val cap = capForSanctuaryLevel(level)
        val count = activeRepo.countActive(sanctuaryId)
        if (count >= cap) return false

        // choose first free index_slot [0..cap-1]
        val used = activeRepo.listActivePetIds(sanctuaryId)
        val slot = (0 until cap).firstOrNull { !used.containsKey(it) } ?: return false

        activeRepo.setSlot(sanctuaryId, slot, petId)
        val ok = petService.setMode(owner, petId, PetMode.RESIDENT_ACTIVE)
        if (ok) EventBus.call(FableResidentActivateEvent(petId, owner))
        return ok
    }

    fun deactivate(owner: UUID, sanctuaryId: Long, petId: UUID): Boolean {
        val pet = petService.getPet(petId) ?: return false
        if (pet.owner != owner) return false
        if (!pet.registered) return false
        if (pet.mode != PetMode.RESIDENT_ACTIVE) return false

        activeRepo.clearPet(sanctuaryId, petId)
        val ok = petService.setMode(owner, petId, PetMode.RESIDENT_INACTIVE)
        if (ok) EventBus.call(FableResidentDeactivateEvent(petId, owner))
        return ok
    }
}
