package com.reiux.lumen.ui.screens

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PersonRemove
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.filled.PauseCircle
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.reiux.lumen.R
import coil3.compose.AsyncImage
import com.reiux.lumen.data.model.GoogleAccount
import com.reiux.lumen.ui.components.AddAccountDialog
import com.reiux.lumen.ui.components.EditDisplayNameDialog
import com.reiux.lumen.ui.components.ExpressiveAlertDialog
import com.reiux.lumen.ui.components.ExpressiveButton
import com.reiux.lumen.ui.components.ExpressiveDialogCallout
import com.reiux.lumen.ui.components.ExpressiveDialogTone
import com.reiux.lumen.ui.components.ExpressiveIconButton
import com.reiux.lumen.ui.components.ExpressiveTonalButton
import com.reiux.lumen.ui.components.LocalFoldPosture
import com.reiux.lumen.ui.components.TabletopSplitLayout
import com.reiux.lumen.ui.components.groupPositionOf
import com.reiux.lumen.ui.components.animatedGroupedCardShape
import com.reiux.lumen.ui.components.rememberExpressivePressed
import com.reiux.lumen.ui.components.rememberHapticClick
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File


@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AccountsScreen(
    accounts: List<GoogleAccount>,
    selectedAccount: GoogleAccount?,
    folders: List<com.reiux.lumen.data.model.BackupFolder> = emptyList(),
    albums: List<com.reiux.lumen.data.network.GoogleAlbum> = emptyList(),
    onSelectAccount: (email: String) -> Unit,
    onAddAccountToken: (token: String) -> Unit,
    onAddAccountCredential: (credential: String) -> Unit,
    onUpdateDisplayName: (email: String, displayName: String) -> Unit,
    onUpdateAvatar: (email: String, uri: Uri) -> Unit,
    onRemoveAccount: (email: String) -> Unit,
    onSetBackupPaused: (email: String, paused: Boolean) -> Unit,
    onClearError: () -> Unit = {},
    isAddingAccount: Boolean,
    addAccountError: String?,
    isUploading: Boolean = false,
    hasAcknowledgedAccountRisk: Boolean = false,
    onAcknowledgeRisk: () -> Unit = {},
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showAddDialog by rememberSaveable { mutableStateOf(false) }
    var accountToRenameEmail by rememberSaveable { mutableStateOf<String?>(null) }
    var accountToRemoveEmail by rememberSaveable { mutableStateOf<String?>(null) }
    var showUploadActiveBlockedDialog by rememberSaveable { mutableStateOf<String?>(null) }
    var targetAvatarAccountEmail by rememberSaveable { mutableStateOf<String?>(null) }
    var showTimeCapsule by rememberSaveable { mutableStateOf(false) }

    val accountToRename = remember(accountToRenameEmail, accounts) {
        accountToRenameEmail?.let { email -> accounts.find { it.email.equals(email, ignoreCase = true) } }
    }
    val accountToRemove = remember(accountToRemoveEmail, accounts) {
        accountToRemoveEmail?.let { email -> accounts.find { it.email.equals(email, ignoreCase = true) } }
    }

    if (showUploadActiveBlockedDialog != null) {
        val activeLabel = selectedAccount?.displayName ?: selectedAccount?.email ?: stringResource(R.string.accounts_active_fallback)
        val msg = if (showUploadActiveBlockedDialog == "switch") {
            stringResource(R.string.accounts_upload_active_switch_msg, activeLabel)
        } else {
            stringResource(R.string.accounts_upload_active_remove_msg, activeLabel)
        }
        ExpressiveAlertDialog(
            onDismissRequest = { showUploadActiveBlockedDialog = null },
            icon = Icons.Rounded.CloudSync,
            title = stringResource(R.string.backup_upload_in_progress_title),
            tone = ExpressiveDialogTone.TERTIARY,
            confirmText = stringResource(R.string.btn_got_it),
            onConfirm = { showUploadActiveBlockedDialog = null }
        ) {
            Text(
                text = msg,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    val handleSelectAccount: (String) -> Unit = { targetEmail ->
        if (isUploading && targetEmail != selectedAccount?.email) {
            showUploadActiveBlockedDialog = "switch"
            Toast.makeText(context, context.getString(R.string.toast_cannot_switch_uploading), Toast.LENGTH_SHORT).show()
        } else {
            onSelectAccount(targetEmail)
        }
    }

    val handleRemoveAccount: (GoogleAccount) -> Unit = { targetAccount ->
        if (isUploading) {
            showUploadActiveBlockedDialog = "remove"
            Toast.makeText(context, context.getString(R.string.toast_cannot_remove_uploading), Toast.LENGTH_SHORT).show()
        } else {
            accountToRemoveEmail = targetAccount.email
        }
    }

    val avatarPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val target = targetAvatarAccountEmail
        if (uri != null && target != null) {
            onUpdateAvatar(target, uri)
            targetAvatarAccountEmail = null
        }
    }

    if (showTimeCapsule) {
        LumenTimeCapsuleDialog(onDismiss = { showTimeCapsule = false })
    }

    var isAddSubmitInFlight by rememberSaveable { mutableStateOf(false) }

    if (showAddDialog || isAddingAccount || addAccountError != null) {
        AddAccountDialog(
            onDismiss = {
                if (!isAddingAccount) {
                    showAddDialog = false
                    onClearError()
                }
            },
            onSubmitToken = {
                isAddSubmitInFlight = true
                onAddAccountToken(it)
            },
            onSubmitCredential = {
                isAddSubmitInFlight = true
                onAddAccountCredential(it)
            },
            onClearError = {
                showAddDialog = true
                onClearError()
            },
            isLoading = isAddingAccount,
            errorMessage = addAccountError,
            hasAcknowledgedAccountRisk = hasAcknowledgedAccountRisk,
            onAcknowledgeRisk = onAcknowledgeRisk
        )
    }

    LaunchedEffect(isAddingAccount, addAccountError, isAddSubmitInFlight) {
        if (!isAddSubmitInFlight || isAddingAccount) return@LaunchedEffect
        isAddSubmitInFlight = false
        if (addAccountError == null) {
            showAddDialog = false
            onClearError()
        }
    }

    if (accountToRename != null) {
        EditDisplayNameDialog(
            initialName = accountToRename.displayName ?: "",
            onDismiss = { accountToRenameEmail = null },
            onSave = { newName ->
                onUpdateDisplayName(accountToRename.email, newName)
                accountToRenameEmail = null
            }
        )
    }

    if (accountToRemove != null) {
        val targetAcc = accountToRemove
        val attachedFolders = folders.count { it.accountEmail == null || it.accountEmail.equals(targetAcc.email, ignoreCase = true) }
        val attachedAlbums = albums.count { it.accountEmail == null || it.accountEmail.equals(targetAcc.email, ignoreCase = true) }

        ExpressiveAlertDialog(
            onDismissRequest = { accountToRemoveEmail = null },
            icon = Icons.Rounded.PersonRemove,
            title = stringResource(R.string.accounts_btn_remove),
            tone = ExpressiveDialogTone.ERROR,
            confirmText = stringResource(R.string.btn_delete),
            onConfirm = {
                onRemoveAccount(targetAcc.email)
                accountToRemoveEmail = null
            },
            dismissText = stringResource(R.string.btn_cancel)
        ) {
            Text(
                text = stringResource(R.string.dialog_remove_account_desc, targetAcc.displayName ?: targetAcc.email),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (attachedFolders > 0 || attachedAlbums > 0) {
                ExpressiveDialogCallout(tone = ExpressiveDialogTone.ERROR) {
                    Text(
                        text = stringResource(R.string.dialog_remove_account_affects, attachedFolders, attachedAlbums),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }
            ExpressiveDialogCallout(tone = ExpressiveDialogTone.SECONDARY) {
                Text(
                    text = stringResource(R.string.remove_account_device_warning),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    val listState = rememberLazyListState()
    LazyColumn(
        state = listState,
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item(key = "header") {
            AccountsHeaderBlock(onBack = onBack, modifier = Modifier.padding(bottom = 8.dp))
        }
        if (accounts.isEmpty()) {
            item(key = "empty") { NoAccountEmptyCard() }
        }
        itemsIndexed(accounts, key = { _, acc -> acc.email }) { _, account ->
            val isActive = selectedAccount?.email.equals(account.email, ignoreCase = true)
            AccountRow(
                account = account,
                isActive = isActive,
                onSelect = { handleSelectAccount(account.email) },
                onRename = { accountToRenameEmail = account.email },
                onChangePicture = {
                    targetAvatarAccountEmail = account.email
                    avatarPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                onLogout = { handleRemoveAccount(account) },
                onBackupPaused = { paused -> onSetBackupPaused(account.email, paused) }
            )
        }
        item(key = "add_account") {
            Spacer(modifier = Modifier.height(8.dp))
            AddAccountRow(onClick = { showAddDialog = true })
        }
    }
}

@Composable
private fun AccountsHeaderBlock(
    onBack: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (onBack != null) {
            ExpressiveIconButton(
                onClick = onBack,
                colors = IconButtonDefaults.iconButtonColors()
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.nav_back)
                )
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.accounts_title),
                style = MaterialTheme.typography.headlineMediumEmphasized,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = stringResource(R.string.accounts_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun NoAccountEmptyCard() {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                modifier = Modifier.size(68.dp),
                shape = MaterialShapes.Flower.toShape(),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.AccountCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(32.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = stringResource(R.string.account_no_selected),
                style = MaterialTheme.typography.titleMediumEmphasized,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.subtitle_no_account),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun AccountRow(
    account: GoogleAccount,
    isActive: Boolean,
    onSelect: () -> Unit,
    onRename: () -> Unit,
    onChangePicture: () -> Unit,
    onLogout: () -> Unit,
    onBackupPaused: (Boolean) -> Unit
) {
    var showMenu by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(24.dp)
    val container = if (isActive) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerLow
    val contentColor = if (isActive) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = shape,
        color = container,
        onClick = onSelect,
        enabled = !isActive
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AccountAvatarThumb(account = account, isActive = isActive)
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = account.displayName?.takeIf { it.isNotBlank() } ?: account.email.substringBefore("@"),
                    style = MaterialTheme.typography.titleMedium,
                    color = contentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (account.backupPaused) {
                    Text(
                        text = stringResource(R.string.accounts_backup_paused),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.error,
                        maxLines = 1
                    )
                }
                Text(
                    text = account.email,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isActive) contentColor.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (isActive) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.padding(end = 4.dp)
                )
            }
            Box {
                androidx.compose.material3.IconButton(onClick = { showMenu = true }) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = stringResource(R.string.accounts_manage),
                        tint = contentColor
                    )
                }
                androidx.compose.material3.DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                    androidx.compose.material3.DropdownMenuItem(
                        text = { Text(stringResource(R.string.accounts_rename)) },
                        leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                        onClick = { showMenu = false; onRename() }
                    )
                    androidx.compose.material3.DropdownMenuItem(
                        text = { Text(stringResource(if (account.backupPaused) R.string.accounts_resume_backup else R.string.accounts_pause_backup)) },
                        leadingIcon = { Icon(if (account.backupPaused) Icons.Rounded.CloudSync else Icons.Filled.PauseCircle, contentDescription = null) },
                        onClick = { showMenu = false; onBackupPaused(!account.backupPaused) }
                    )
                    androidx.compose.material3.DropdownMenuItem(
                        text = { Text(stringResource(R.string.accounts_change_picture)) },
                        leadingIcon = { Icon(Icons.Rounded.PhotoCamera, contentDescription = null) },
                        onClick = { showMenu = false; onChangePicture() }
                    )
                    androidx.compose.material3.DropdownMenuItem(
                        text = { Text(stringResource(R.string.accounts_logout)) },
                        leadingIcon = { Icon(Icons.Rounded.PersonRemove, contentDescription = null) },
                        onClick = { showMenu = false; onLogout() }
                    )
                }
            }
        }
    }
}

@Composable
private fun AccountAvatarThumb(account: GoogleAccount, isActive: Boolean) {
    val shape = MaterialShapes.Cookie9Sided.toShape()
    Surface(
        modifier = Modifier.size(52.dp).clip(shape),
        shape = shape,
        color = if (isActive) MaterialTheme.colorScheme.surface.copy(alpha = 0.35f) else MaterialTheme.colorScheme.surfaceContainerHighest
    ) {
        val avatarFile = account.avatarPath?.let { File(it) }
        if (avatarFile != null && avatarFile.exists()) {
            AsyncImage(
                model = avatarFile,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = (account.displayName?.takeIf { it.isNotBlank() } ?: account.email).take(1).uppercase(),
                    style = MaterialTheme.typography.titleLarge,
                    color = if (isActive) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun AddAccountRow(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(24.dp)
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(Icons.Rounded.Add, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface)
            Spacer(Modifier.width(10.dp))
            Text(
                text = stringResource(R.string.accounts_btn_add),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
fun LumenTimeCapsuleDialog(
    onDismiss: () -> Unit
) {
    ExpressiveAlertDialog(
        onDismissRequest = onDismiss,
        icon = Icons.Rounded.CameraAlt,
        title = "G-photos Memory Capsule",
        tone = ExpressiveDialogTone.PRIMARY,
        confirmText = "Close Capsule",
        onConfirm = onDismiss
    ) {
        ExpressiveDialogCallout(tone = ExpressiveDialogTone.SECONDARY) {
            Text(
                text = "Preserved Lifetime Stats",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "• Pixels Preserved: 4.2 Trillion",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "• Space Saved: 133.7 GB",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "• Photos Protected: ∞",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "• Account Status: Verified & Encrypted",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
