package gg.tan.fablepet.pets.species

import gg.tan.fablepet.util.WeightedEntry

enum class UtilityRollMode {
    INDEPENDENT,
    CHOOSE_ONE,
    FORCED_ONE;

    companion object {
        fun parse(raw: String?): UtilityRollMode = when (raw?.trim()?.lowercase()) {
            "choose_one" -> CHOOSE_ONE
            "forced_one" -> FORCED_ONE
            else -> INDEPENDENT
        }
    }
}

data class StatRange(val min: Int, val max: Int) {
    init {
        require(max >= min) { "Invalid range: $min..$max" }
    }
}

data class SpeciesConfig(
    val speciesId: String,
    val starPool: List<WeightedEntry<Int>>,
    val personalityPool: List<WeightedEntry<String>>,
    val utilityMode: UtilityRollMode,
    val utilityIndependentChanceMountable: Double,
    val utilityIndependentChancePickup: Double,
    val skillSlotsByStar: Map<Int, Int>,
    val statsByStar: Map<Int, Map<String, StatRange>>
)
