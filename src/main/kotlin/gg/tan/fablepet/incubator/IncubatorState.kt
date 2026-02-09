package gg.tan.fablepet.incubator

enum class IncubatorState {
    EMPTY,
    WAIT_CONFIRM,
    INCUBATING,
    READY;

    companion object {
        fun fromDb(raw: String): IncubatorState = valueOf(raw)
    }
}
