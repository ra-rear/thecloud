package com.reiux.lumen.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import coil3.ImageLoader
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import com.reiux.lumen.ui.GPhotosImageExtras
import com.drdisagree.teledrive.presentation.components.colorOsSpringPress
import com.drdisagree.teledrive.presentation.components.glass.GlassAlertDialog
import com.drdisagree.teledrive.presentation.components.glass.GlassModalBottomSheet
import com.drdisagree.teledrive.presentation.theme.ColorOsStyle
import com.reiux.lumen.LumenEngine
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.reiux.lumen.R
import com.reiux.lumen.data.network.GoogleAlbum

sealed class AlbumChoice {
    object None : AlbumChoice()
    object AutoFolderName : AlbumChoice()
    object ByMonth : AlbumChoice()
    data class CustomAlbum(val album: GoogleAlbum) : AlbumChoice()

    @Composable
    fun displayLabel(folderName: String? = null, monthName: String? = null): String {
        return when (this) {
            is None -> stringResource(R.string.album_choice_none)
            is AutoFolderName -> if (folderName != null) stringResource(R.string.album_choice_folder, folderName) else stringResource(R.string.album_choice_folder_generic)
            is ByMonth -> if (monthName != null) stringResource(R.string.album_choice_month, monthName) else stringResource(R.string.album_choice_month_generic)
            is CustomAlbum -> album.title
        }
    }
}

val AlbumChoiceSaver: Saver<AlbumChoice, ArrayList<String>> = Saver(
    save = { choice ->
        when (choice) {
            is AlbumChoice.None -> arrayListOf("none")
            is AlbumChoice.AutoFolderName -> arrayListOf("auto")
            is AlbumChoice.ByMonth -> arrayListOf("month")
            is AlbumChoice.CustomAlbum -> arrayListOf(
                "custom",
                choice.album.mediaKey,
                choice.album.title,
                choice.album.accountEmail ?: "",
                choice.album.isMissing.toString()
            )
        }
    },
    restore = { list ->
        when (list.firstOrNull()) {
            "auto" -> AlbumChoice.AutoFolderName
            "month" -> AlbumChoice.ByMonth
            "custom" -> AlbumChoice.CustomAlbum(
                GoogleAlbum(
                    mediaKey = list.getOrElse(1) { "" },
                    title = list.getOrElse(2) { "" },
                    accountEmail = list.getOrElse(3) { "" }.ifBlank { null },
                    isMissing = list.getOrElse(4) { "false" }.toBoolean()
                )
            )
            else -> AlbumChoice.None
        }
    }
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlbumPickerRow(
    choice: AlbumChoice,
    onChoiceSelected: (AlbumChoice) -> Unit,
    savedAlbums: List<GoogleAlbum>,
    accounts: List<com.reiux.lumen.data.model.GoogleAccount> = emptyList(),
    activeAccount: com.reiux.lumen.data.model.GoogleAccount? = null,
    isManualUploadDialog: Boolean = false,
    folderDisplayName: String? = null,
    currentMonthName: String? = null,
    onAddAlbum: (keyOrUrl: String, nickname: String, targetEmail: String?) -> GoogleAlbum = { key, nick, email -> GoogleAlbum(key, nick, email) },
    onRefreshAlbums: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var showSheet by rememberSaveable { mutableStateOf(false) }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable { showSheet = true },
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Rounded.PhotoLibrary,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = stringResource(R.string.album_row_prefix, choice.displayLabel(folderDisplayName, currentMonthName)),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = stringResource(R.string.album_desc_select),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    if (showSheet) {
        AlbumDestinationBottomSheet(
            choice = choice,
            onChoiceSelected = {
                onChoiceSelected(it)
                showSheet = false
            },
            savedAlbums = savedAlbums,
            accounts = accounts,
            activeAccount = activeAccount,
            isManualUploadDialog = isManualUploadDialog,
            folderDisplayName = folderDisplayName,
            currentMonthName = currentMonthName,
            onAddAlbum = onAddAlbum,
            onRefreshAlbums = onRefreshAlbums,
            onDismiss = { showSheet = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlbumDestinationBottomSheet(
    choice: AlbumChoice,
    onChoiceSelected: (AlbumChoice) -> Unit,
    savedAlbums: List<GoogleAlbum>,
    accounts: List<com.reiux.lumen.data.model.GoogleAccount> = emptyList(),
    activeAccount: com.reiux.lumen.data.model.GoogleAccount? = null,
    isManualUploadDialog: Boolean = false,
    folderDisplayName: String? = null,
    currentMonthName: String? = null,
    onAddAlbum: (keyOrUrl: String, nickname: String, targetEmail: String?) -> GoogleAlbum = { key, nick, email -> GoogleAlbum(key, nick, email) },
    onRefreshAlbums: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    var showCreateAlbumDialog by rememberSaveable { mutableStateOf(false) }
    var newAlbumName by rememberSaveable { mutableStateOf("") }
    val context = LocalContext.current
    val imageLoader = remember(context) { LumenEngine.get(context).gphotosImageLoader }
    val accountAlbums = remember(savedAlbums, activeAccount) {
        val email = activeAccount?.email
        if (email.isNullOrBlank()) savedAlbums
        else savedAlbums.filter { it.accountEmail.isNullOrBlank() || it.accountEmail.equals(email, ignoreCase = true) }
    }
    LaunchedEffect(activeAccount?.email) {
        if (onRefreshAlbums != null && (accountAlbums.isEmpty() || accountAlbums.all { it.thumbUrl.isBlank() })) {
            onRefreshAlbums()
        }
    }
    @Suppress("DEPRECATION")
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val foldPosture = LocalFoldPosture.current
    val screenHeightDp = LocalConfiguration.current.screenHeightDp.dp
    val tabletopHeightMod = if (foldPosture.isTabletop) {
        Modifier.heightIn(max = foldPosture.tabletopBottomSheetMaxHeight(screenHeightDp))
    } else {
        Modifier
    }

    GlassModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(tabletopHeightMod)
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.album_sheet_dest_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Albums fetched from Google Photos",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (onRefreshAlbums != null) {
                    IconButton(
                        onClick = onRefreshAlbums,
                        modifier = Modifier.colorOsSpringPress(0.90f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Refresh Google Photos albums"
                        )
                    }
                }
            }

            // Primary "+ Create new album" button matching Gallery's Add-to-album sheet
            Surface(
                onClick = {
                    newAlbumName = ""
                    showCreateAlbumDialog = true
                },
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                border = ColorOsStyle.glassBorder(emphasized = true),
                modifier = Modifier
                    .fillMaxWidth()
                    .colorOsSpringPress(0.96f)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = "Create new album",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }

            HorizontalDivider()

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 380.dp)
            ) {
                // Option 1: No album
                item {
                    AlbumChoiceCardRow(
                        title = stringResource(R.string.album_choice_none),
                        subtitle = stringResource(R.string.album_choice_none_sub),
                        fallbackIcon = Icons.Rounded.DoNotDisturbOn,
                        isSelected = choice is AlbumChoice.None,
                        onClick = { onChoiceSelected(AlbumChoice.None) }
                    )
                }

                // Option 2: Named after folder (folder dialogs only)
                if (!isManualUploadDialog) {
                    item {
                        AlbumChoiceCardRow(
                            title = stringResource(R.string.album_choice_folder_generic),
                            subtitle = if (folderDisplayName != null) {
                                stringResource(R.string.album_choice_folder_sub, folderDisplayName)
                            } else {
                                stringResource(R.string.album_choice_folder_sub_generic)
                            },
                            fallbackIcon = Icons.Rounded.DriveFileRenameOutline,
                            isSelected = choice is AlbumChoice.AutoFolderName,
                            onClick = { onChoiceSelected(AlbumChoice.AutoFolderName) }
                        )
                    }
                }

                // Option 3: By month (Manual upload dialog only)
                if (isManualUploadDialog) {
                    item {
                        AlbumChoiceCardRow(
                            title = stringResource(R.string.album_choice_month_generic),
                            subtitle = if (currentMonthName != null) stringResource(R.string.album_choice_month_sub, currentMonthName) else null,
                            fallbackIcon = Icons.Rounded.CalendarMonth,
                            isSelected = choice is AlbumChoice.ByMonth,
                            onClick = { onChoiceSelected(AlbumChoice.ByMonth) }
                        )
                    }
                }

                // Google Photos albums with cover photos & key endings
                if (accountAlbums.isEmpty()) {
                    item {
                        Text(
                            text = "No Google Photos albums loaded yet — tap refresh above or create a new album.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp)
                        )
                    }
                } else {
                    items(accountAlbums, key = { "${it.accountEmail}:${it.mediaKey}:${it.title}" }) { album ->
                        AlbumCoverCardRow(
                            title = album.title,
                            subtitle = album.getSubtitle(),
                            thumbUrl = album.thumbUrl,
                            imageLoader = imageLoader,
                            accountEmail = album.accountEmail ?: activeAccount?.email,
                            isSelected = choice is AlbumChoice.CustomAlbum && choice.album.mediaKey == album.mediaKey,
                            onClick = { onChoiceSelected(AlbumChoice.CustomAlbum(album)) }
                        )
                    }
                }
            }
        }
    }

    if (showCreateAlbumDialog) {
        GlassAlertDialog(
            onDismissRequest = { showCreateAlbumDialog = false },
            title = { Text("Create new album") },
            text = {
                OutlinedTextField(
                    value = newAlbumName,
                    onValueChange = { newAlbumName = it },
                    placeholder = { Text("Album name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            dismissButton = {
                TextButton(onClick = { showCreateAlbumDialog = false }) {
                    Text("Cancel")
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val trimmed = newAlbumName.trim()
                        if (trimmed.isNotBlank()) {
                            val created = onAddAlbum(trimmed, trimmed, activeAccount?.email)
                            showCreateAlbumDialog = false
                            onChoiceSelected(AlbumChoice.CustomAlbum(created))
                        }
                    },
                    enabled = newAlbumName.isNotBlank()
                ) {
                    Text("Create")
                }
            }
        )
    }
}

/**
 * Shared album row card with 44dp rounded cover thumbnail — reused identically by both
 * Gallery's Add-to-album sheet and Folders' Select-album destination sheet.
 */
@Composable
fun AlbumCoverCardRow(
    title: String,
    subtitle: String?,
    thumbUrl: String,
    imageLoader: ImageLoader,
    accountEmail: String? = null,
    isSelected: Boolean = false,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    var loadFailed by remember(thumbUrl, accountEmail) { mutableStateOf(false) }
    val request = remember(context, thumbUrl, accountEmail) {
        if (thumbUrl.isBlank()) null
        else ImageRequest.Builder(context)
            .data(thumbUrl)
            .apply {
                if (!accountEmail.isNullOrBlank()) {
                    extras[GPhotosImageExtras.AccountEmail] = accountEmail
                }
            }
            .build()
    }
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (isSelected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f)
        } else {
            ColorOsStyle.subtleCardColor()
        },
        border = if (isSelected) {
            BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.72f))
        } else {
            ColorOsStyle.glassBorder(emphasized = false)
        },
        modifier = Modifier
            .fillMaxWidth()
            .colorOsSpringPress(0.96f)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.size(44.dp)
            ) {
                if (request != null && !loadFailed) {
                    AsyncImage(
                        model = request,
                        imageLoader = imageLoader,
                        contentDescription = title,
                        contentScale = ContentScale.Crop,
                        onError = { loadFailed = true },
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                        Icon(
                            imageVector = Icons.Outlined.PhotoLibrary,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (isSelected) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = "Selected",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun AlbumChoiceCardRow(
    title: String,
    subtitle: String?,
    fallbackIcon: ImageVector,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (isSelected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f)
        } else {
            ColorOsStyle.subtleCardColor()
        },
        border = if (isSelected) {
            BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.72f))
        } else {
            ColorOsStyle.glassBorder(emphasized = false)
        },
        modifier = Modifier
            .fillMaxWidth()
            .colorOsSpringPress(0.96f)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (isSelected) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                },
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                    Icon(
                        imageVector = fallbackIcon,
                        contentDescription = null,
                        tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (isSelected) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = "Selected",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
