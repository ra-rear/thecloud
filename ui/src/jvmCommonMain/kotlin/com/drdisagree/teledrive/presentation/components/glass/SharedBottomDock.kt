package com.drdisagree.teledrive.presentation.components.glass

import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.drdisagree.teledrive.presentation.copy.BackupActivityTab

/**
 * Coordinates the single persistent [FloatingGlassNavBar] hosted at the root of `TeleDriveApp`
 * so switching between TeleDrive and G-photos never destroys, reloads, or re-records a second
 * bottom dock or GPU blur layer.
 */
@Stable
class SharedBottomDockController {
    var teledriveVisible by mutableStateOf(true)
    var teledriveSelectedIndex by mutableIntStateOf(0)
    var lumenVisible by mutableStateOf(false)
    var lumenSelectedIndex by mutableIntStateOf(0)
    var lumenSecondLabel by mutableStateOf("Folders")
    var activityOverlayOpen by mutableStateOf(false)
    var requestedActivityTab by mutableStateOf<BackupActivityTab?>(null)
    var onSelectTeledriveTab: ((Int) -> Unit)? = null
    var onSelectLumenTab: ((Int) -> Unit)? = null
}

val LocalSharedBottomDock = compositionLocalOf<SharedBottomDockController?> { null }
