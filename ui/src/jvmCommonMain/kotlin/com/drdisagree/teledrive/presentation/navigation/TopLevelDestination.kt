package com.drdisagree.teledrive.presentation.navigation

import org.jetbrains.compose.resources.StringResource
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FolderCopy
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.FolderCopy
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.ui.graphics.vector.ImageVector
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.nav_files
import com.drdisagree.teledrive.resources.nav_gallery
import com.drdisagree.teledrive.resources.nav_home
import com.drdisagree.teledrive.resources.nav_settings

enum class TopLevelDestination(
    val route: Route,
    val labelRes: StringResource,
    val icon: ImageVector,
    val selectedIcon: ImageVector
) {
    HOME(Route.Home, Res.string.nav_home, Icons.Outlined.Home, Icons.Rounded.Home),
    FILES(Route.Files(), Res.string.nav_files, Icons.Outlined.FolderCopy, Icons.Rounded.FolderCopy),
    GALLERY(Route.Gallery, Res.string.nav_gallery, Icons.Outlined.PhotoLibrary, Icons.Rounded.PhotoLibrary),
    SETTINGS(Route.Settings, Res.string.nav_settings, Icons.Outlined.Settings, Icons.Rounded.Settings)
}
