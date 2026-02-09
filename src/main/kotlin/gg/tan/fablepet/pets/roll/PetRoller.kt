package gg.tan.fablepet.pets.roll

import gg.tan.fablepet.pets.species.SpeciesConfig
import gg.tan.fablepet.pets.species.UtilityRollMode
import gg.tan.fablepet.util.WeightedPicker
import java.util.concurrent.ThreadLocalRandom

data class RolledPet(
    val speciesId: String,
    val star: Int,
    val personalityId: String,
    val utilityMountable: Boolean,
    val utilityPickup: Boolean,
    val skillSlots: Int,
    val stats: Map<String, Int>
)

object PetRoller {

    fun roll(species: SpeciesConfig): RolledPet {
        val star = WeightedPicker.pick(species.starPool)
        val personality = WeightedPicker.pick(species.personalityPool)
        val slots = species.skillSlotsByStar[star] ?: 0

        val util = rollUtility(species)

        val statsRanges = species.statsByStar[star].orEmpty()
        val stats = statsRanges.mapValues { (_, range) ->
            ThreadLocalRandom.current().nextInt(range.min, range.max + 1)
        }

        return RolledPet(
            speciesId = species.speciesId,
            star = star,
            personalityId = personality,
            utilityMountable = util.first,
            utilityPickup = util.second,
            skillSlots = slots,
            stats = stats
        )
    }

    private fun rollUtility(species: SpeciesConfig): Pair<Boolean, Boolean> {
        val r = ThreadLocalRandom.current()
        return when (species.utilityMode) {
            UtilityRollMode.INDEPENDENT -> {
                val m = r.nextDouble() < species.utilityIndependentChanceMountable
                val p = r.nextDouble() < species.utilityIndependentChancePickup
                m to p
            }
            UtilityRollMode.CHOOSE_ONE -> {
                val roll = r.nextInt(3) // 0 none, 1 mount, 2 pickup
                when (roll) {
                    1 -> true to false
                    2 -> false to true
                    else -> false to false
                }
            }
            UtilityRollMode.FORCED_ONE -> {
                if (r.nextBoolean()) true to false else false to true
            }
        }
    }
}
