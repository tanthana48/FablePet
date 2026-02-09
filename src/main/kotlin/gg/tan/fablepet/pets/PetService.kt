package gg.tan.fablepet.pets

import gg.tan.fablepet.incubator.EggConfigService
import gg.tan.fablepet.pets.db.PetRepository
import gg.tan.fablepet.pets.roll.PetRoller
import gg.tan.fablepet.pets.species.SpeciesConfigService
import gg.tan.fablepet.util.JsonUtil
import gg.tan.fablepet.util.WeightedPicker
import org.bukkit.plugin.Plugin
import java.util.UUID

class PetService(
    private val plugin: Plugin,
    private val config: gg.tan.fablepet.config.ConfigService,
    private val eggConfigService: EggConfigService,
    private val speciesConfigService: SpeciesConfigService,
    private val petRepository: PetRepository
) {
    fun createOwnerlessFromEggCollect(eggKey: String): UUID {
        val eggCfg = eggConfigService.get(eggKey) ?: error("Unknown eggKey=$eggKey")
        val speciesId = WeightedPicker.pick(eggCfg.speciesPool)
        val species = speciesConfigService.get(speciesId) ?: error("Unknown speciesId=$speciesId (rolled from egg=$eggKey)")

        val rolled = PetRoller.roll(species)
        val petId = UUID.randomUUID()

        val levelDefault = config.configYml.getInt("pets.defaults.level", 1).coerceAtLeast(1)
        val expDefault = config.configYml.getLong("pets.defaults.exp", 0L).coerceAtLeast(0L)

        val hungerDefault = config.configYml.getInt("pets.defaults.hunger", 100)
        val dirtDefault = config.configYml.getInt("pets.defaults.dirt", 0)
        val energyDefault = config.configYml.getInt("pets.defaults.energy", 100)
        val moodDefault = config.configYml.getString("pets.defaults.mood") ?: MoodId.NEUTRAL
        val statsJson = JsonUtil.toSimpleJson(rolled.stats)

        petRepository.insertOwnerlessUnregistered(
            petId = petId,
            speciesId = rolled.speciesId,
            star = rolled.star,
            personalityId = rolled.personalityId,
            utilityMountable = rolled.utilityMountable,
            utilityPickup = rolled.utilityPickup,
            skillSlots = rolled.skillSlots,
            level = levelDefault,
            exp = expDefault,
            hunger = hungerDefault,
            dirt = dirtDefault,
            mood = moodDefault,
            energy = energyDefault,
            statsJson = statsJson
        )

        return petId
    }

    fun register(petId: UUID, owner: UUID, sanctuaryId: Long): Boolean =
        petRepository.registerToOwner(petId, owner, sanctuaryId)

    fun unregister(petId: UUID, owner: UUID): Boolean =
        petRepository.unregisterToOwnerless(petId, owner)

    fun setMode(owner: UUID, petId: UUID, mode: PetMode): Boolean =
        petRepository.setMode(petId, owner, mode)

    fun updateEnergyAndDepleted(petId: UUID, energy: Int, depleted: Boolean) =
        petRepository.updateEnergyAndDepleted(petId, energy, depleted)

    fun listOwnerPets(owner: UUID, limit: Int = 21, offset: Int = 0) =
        petRepository.listRegisteredByOwner(owner, limit, offset)

    fun getPet(petId: UUID) = petRepository.findById(petId)
}
