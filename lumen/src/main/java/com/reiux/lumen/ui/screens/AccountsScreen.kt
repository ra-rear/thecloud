package com.reiux.lumen.ui.screens

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.DriveFileRenameOutline
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.PersonRemove
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.drdisagree.teledrive.presentation.common.add
import com.drdisagree.teledrive.presentation.components.ManagementAddRow
import com.drdisagree.teledrive.presentation.components.ManagementListRow
import com.drdisagree.teledrive.presentation.components.ManagementMenuAction
import com.drdisagree.teledrive.presentation.components.VerticalScrollbar
import com.drdisagree.teledrive.presentation.components.glass.GlassScaffold
import com.drdisagree.teledrive.presentation.components.glass.GlassToolbarItem
import com.drdisagree.teledrive.presentation.components.glass.GlassToolbarTitle
import com.drdisagree.teledrive.presentation.components.liftedTopAppBarColors
import com.drdisagree.teledrive.presentation.components.rememberToolbarLift
import com.reiux.lumen.R
import com.reiux.lumen.data.model.GoogleAccount
import com.reiux.lumen.ui.components.AddAccountDialog
import com.reiux.lumen.ui.components.EditDisplayNameDialog
import com.reiux.lumen.ui.components.ExpressiveAlertDialog
import com.reiux.lumen.ui.components.ExpressiveDialogCallout
import com.reiux.lumen.ui.components.ExpressiveDialogTone
import java.io.File
import kotlin.math.absoluteValue

@OptIn(ExperimentalMaterial3Api::class)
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
    val lifted by rememberToolbarLift(listState)

    GlassScaffold(
        backdropScrollActive = { listState.isScrollInProgress },
        topBar = {
            TopAppBar(
                colors = liftedTopAppBarColors(lifted),
                title = {
                    GlassToolbarTitle { Text(stringResource(R.string.accounts_title)) }
                },
                navigationIcon = {
                    GlassToolbarItem {
                        IconButton(onClick = { onBack?.invoke() }) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.nav_back)
                            )
                        }
                    }
                }
            )
        }
    ) { padding ->
        Box(modifier = modifier) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = padding.add(horizontal = 16.dp, top = 8.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (accounts.isEmpty()) {
                    item(key = "empty") {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(top = 48.dp, bottom = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AccountCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(56.dp)
                            )
                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = stringResource(R.string.account_no_selected),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = stringResource(R.string.subtitle_no_account),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                itemsIndexed(accounts, key = { _, acc -> acc.email }) { _, account ->
                    val isActive = selectedAccount?.email.equals(account.email, ignoreCase = true)
                    ManagementListRow(
                        title = account.displayName?.takeIf { it.isNotBlank() } ?: account.email.substringBefore("@"),
                        subtitle = account.email,
                        isActive = isActive,
                        pausedLabel = if (account.backupPaused) stringResource(R.string.accounts_backup_paused) else null,
                        activeContentDescription = stringResource(R.string.accounts_active_badge),
                        menuContentDescription = stringResource(R.string.accounts_manage),
                        onOpen = { handleSelectAccount(account.email) },
                        avatar = { GoogleAccountAvatar(account = account, size = 48.dp) },
                        actions = listOf(
                            ManagementMenuAction(
                                text = stringResource(R.string.accounts_rename),
                                icon = Icons.Filled.DriveFileRenameOutline,
                                onClick = { accountToRenameEmail = account.email }
                            ),
                            ManagementMenuAction(
                                text = stringResource(if (account.backupPaused) R.string.accounts_resume_backup else R.string.accounts_pause_backup),
                                icon = if (account.backupPaused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                                onClick = { onSetBackupPaused(account.email, !account.backupPaused) }
                            ),
                            ManagementMenuAction(
                                text = stringResource(R.string.accounts_change_picture),
                                icon = Icons.Filled.AddAPhoto,
                                onClick = {
                                    targetAvatarAccountEmail = account.email
                                    avatarPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                }
                            ),
                            ManagementMenuAction(
                                text = stringResource(R.string.accounts_logout),
                                icon = Icons.AutoMirrored.Filled.Logout,
                                onClick = { handleRemoveAccount(account) }
                            )
                        )
                    )
                }
                item(key = "add_account") {
                    ManagementAddRow(
                        label = stringResource(R.string.accounts_btn_add),
                        onClick = { showAddDialog = true }
                    )
                }
            }
            VerticalScrollbar(listState, PaddingValues(top = padding.calculateTopPadding(), bottom = padding.calculateBottomPadding()))
        }
    }
}

@Composable
private fun GoogleAccountAvatar(account: GoogleAccount, size: Dp) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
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
            val gradient = ACCOUNT_GRADIENTS[(account.email.hashCode().absoluteValue % ACCOUNT_GRADIENTS.size)]
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(gradient))
            ) {
                Text(
                    text = (account.displayName?.takeIf { it.isNotBlank() } ?: account.email).take(1).uppercase(),
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }
    }
}

private val ACCOUNT_GRADIENTS = listOf(
    listOf(Color(0xFFFF845E), Color(0xFFD45246)),
    listOf(Color(0xFFFEBB5B), Color(0xFFF68136)),
    listOf(Color(0xFFB694F9), Color(0xFF6C61DF)),
    listOf(Color(0xFF9AD164), Color(0xFF46BA43)),
    listOf(Color(0xFF5BCBE3), Color(0xFF359AD4)),
    listOf(Color(0xFF5CAFFA), Color(0xFF408ACF)),
    listOf(Color(0xFFFF8AAC), Color(0xFFD95574))
)

@Composable
fun LumenTimeCapsuleDialog(
    onDismiss: () -> Unit
) {
    ExpressiveAlertDialog(
        onDismissRequest = onDismiss,
        icon = Icons.Rounded.CloudSync,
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
