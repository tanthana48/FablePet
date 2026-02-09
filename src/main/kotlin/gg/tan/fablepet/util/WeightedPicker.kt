package gg.tan.fablepet.util

import java.util.concurrent.ThreadLocalRandom

data class WeightedEntry<T>(val value: T, val weight: Double)

object WeightedPicker {
    fun <T> pick(entries: List<WeightedEntry<T>>): T {
        require(entries.isNotEmpty()) { "Cannot pick from empty entries" }
        val total = entries.sumOf { it.weight.coerceAtLeast(0.0) }
        require(total > 0.0) { "Total weight must be > 0" }

        var r = ThreadLocalRandom.current().nextDouble(total)
        for (e in entries) {
            val w = e.weight.coerceAtLeast(0.0)
            if (w <= 0.0) continue
            r -= w
            if (r <= 0.0) return e.value
        }
        return entries.last().value
    }
}
