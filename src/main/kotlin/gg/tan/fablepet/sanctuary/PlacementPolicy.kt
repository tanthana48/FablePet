package gg.tan.fablepet.sanctuary

enum class PlacementPolicy {
    DENY,
    REPLACE,
    MULTIPLE;

    companion object {
        fun parse(raw: String?): PlacementPolicy {
            return when (raw?.trim()?.lowercase()) {
                "deny" -> DENY
                "multiple" -> MULTIPLE
                else -> REPLACE
            }
        }
    }
}
