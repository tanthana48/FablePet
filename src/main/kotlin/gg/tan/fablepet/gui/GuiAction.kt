package gg.tan.fablepet.gui

sealed interface GuiAction {
    data object Close : GuiAction
    data class Open(val menuId: String) : GuiAction
    data class Message(val messageKey: String) : GuiAction

    data object SanctuaryRemoveRequest : GuiAction
    data object SanctuaryRemoveConfirm : GuiAction
    data object SanctuaryRemoveCancel : GuiAction

    data object IncubatorConfirm : GuiAction
    data object IncubatorCancel : GuiAction
    data object IncubatorCollect : GuiAction

    data object PetRegister : GuiAction
    data object PetUnregister : GuiAction

    data object PetActivateResident : GuiAction
    data object PetDeactivateResident : GuiAction
    data object PetSetCompanion : GuiAction
    data object PetUnsetCompanion : GuiAction

    companion object {
        fun parse(raw: String?): GuiAction? {
            val s = raw?.trim().orEmpty()
            if (s.isBlank()) return null

            val parts = s.split(" ", limit = 2)
            return when (parts[0].uppercase()) {
                "CLOSE" -> Close
                "OPEN" -> Open(parts.getOrNull(1)?.trim().orEmpty())
                "MESSAGE" -> Message(parts.getOrNull(1)?.trim().orEmpty())

                "SANCTUARY_REMOVE_REQUEST" -> SanctuaryRemoveRequest
                "SANCTUARY_REMOVE_CONFIRM" -> SanctuaryRemoveConfirm
                "SANCTUARY_REMOVE_CANCEL" -> SanctuaryRemoveCancel

                "INCUBATOR_CONFIRM" -> IncubatorConfirm
                "INCUBATOR_CANCEL" -> IncubatorCancel
                "INCUBATOR_COLLECT" -> IncubatorCollect

                "PET_REGISTER" -> PetRegister
                "PET_UNREGISTER" -> PetUnregister

                "PET_ACTIVATE_RESIDENT" -> PetActivateResident
                "PET_DEACTIVATE_RESIDENT" -> PetDeactivateResident
                "PET_SET_COMPANION" -> PetSetCompanion
                "PET_UNSET_COMPANION" -> PetUnsetCompanion

                else -> null
            }
        }
    }
}
