package gg.tan.fablepet.gui

import java.util.UUID

data class GuiSession(
    val menuId: String,
    val sanctuaryId: Long? = null,
    val readonly: Boolean = false,
    val petId: UUID? = null
)
