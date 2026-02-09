package gg.tan.fablepet.incubator

import gg.tan.fablepet.util.WeightedEntry

data class EggConfig(
    val eggKey: String,
    val hatchTimeSeconds: Long,
    val speciesPool: List<WeightedEntry<String>>,
    val eggMythicMobPool: List<WeightedEntry<String>>,
    val hologramIncubating: String,
    val hologramReady: String
)
