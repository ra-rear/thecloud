package com.drdisagree.teledrive.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.FolderCopy
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.drdisagree.teledrive.presentation.components.glass.GlassModalBottomSheet
import com.drdisagree.teledrive.presentation.theme.ColorOsStyle
import com.drdisagree.teledrive.presentation.theme.LocalColorOsMode
import com.drdisagree.teledrive.presentation.theme.LocalPureBlack

@Composable
fun auroraCardColor(): Color {
    val pureBlack = LocalPureBlack.current
    val dark = ColorOsStyle.isDark()
    return when {
        pureBlack && dark -> Color(0xFF0A0A0F).copy(alpha = 0.80f)
        dark -> MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.78f)
        else -> MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.84f)
    }
}

@Composable
fun auroraBorder(): BorderStroke =
    ColorOsStyle.glassBorder(emphasized = false)
        ?: BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))

/**
 * Shared lightweight Aurora ambient glow background tuned for Light, Dark & Pure Black AMOLED.
 * Uses drawWithCache so radial gradient shaders are allocated only on size/theme change.
 */
fun Modifier.auroraBackground(): Modifier = composed {
    val pureBlack = LocalPureBlack.current
    val liquidGlass = LocalColorOsMode.current
    val isDark = ColorOsStyle.isDark()
    val primaryColor = MaterialTheme.colorScheme.primary
    val tertiaryColor = MaterialTheme.colorScheme.tertiary

    if (!liquidGlass) {
        this
    } else {
        drawWithCache {
            val a1 = if (pureBlack && isDark) 0.14f else if (isDark) 0.20f else 0.12f
            val a2 = if (pureBlack && isDark) 0.11f else if (isDark) 0.16f else 0.10f
            val a3 = if (pureBlack && isDark) 0.08f else if (isDark) 0.11f else 0.08f
            val c1 = Offset(size.width * 0.16f, size.height * 0.26f)
            val r1 = size.width * 0.72f
            val b1 = Brush.radialGradient(listOf(primaryColor.copy(alpha = a1), Color.Transparent), c1, r1)
            val c2 = Offset(size.width * 0.90f, size.height * 0.48f)
            val r2 = size.width * 0.68f
            val b2 = Brush.radialGradient(listOf(tertiaryColor.copy(alpha = a2), Color.Transparent), c2, r2)
            val c3 = Offset(size.width * 0.10f, size.height * 0.80f)
            val r3 = size.width * 0.62f
            val b3 = Brush.radialGradient(listOf(Color(0xFF00BFA6).copy(alpha = a3), Color.Transparent), c3, r3)
            onDrawBehind {
                drawCircle(brush = b1, radius = r1, center = c1)
                drawCircle(brush = b2, radius = r2, center = c2)
                drawCircle(brush = b3, radius = r3, center = c3)
            }
        }
    }
}

enum class BackupActivityStatus {
    COMPLETED,
    RUNNING,
    PAUSED,
    FAILED,
    QUEUED,
    CANCELLED
}

data class BackupActivityRowData(
    val id: String,
    val title: String,
    val subtitle: String,
    val status: BackupActivityStatus,
    val progressPct: Int = 0,
    val onClick: () -> Unit = {}
)

data class BackupLiveStripData(
    val title: String,
    val subtitle: String,
    val progress: Float,
    val isPaused: Boolean,
    val accentColor: Color,
    val pauseResumeLabel: String,
    val cancelContentDescription: String = "Cancel",
    val onPauseResume: () -> Unit,
    val onCancel: () -> Unit
)

/**
 * Single shared "Backup & Activity" Liquid Glass sheet used identically by BOTH
 * TeleDrive Home and G-photos Home so neither workspace duplicates UI or logic.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackupAndActivitySheet(
    subtitle: String,
    headerActionLabel: String,
    onHeaderAction: () -> Unit,
    primaryActionLabel: String,
    primaryActionIsSync: Boolean,
    primaryActionEnabled: Boolean,
    onPrimaryAction: () -> Unit,
    onPickMedia: () -> Unit,
    onPickFiles: () -> Unit,
    onAddFolder: () -> Unit,
    liveStrip: BackupLiveStripData? = null,
    secondaryLinkLabel: String? = null,
    onSecondaryLink: (() -> Unit)? = null,
    extraLinkLabel: String? = null,
    onExtraLink: (() -> Unit)? = null,
    activityActionLabel: String? = null,
    onActivityAction: (() -> Unit)? = null,
    recentItems: List<BackupActivityRowData>,
    emptyActivityMessage: String = "No recent activity yet",
    onDismiss: () -> Unit
) {
    GlassModalBottomSheet(onDismissRequest = onDismiss) {
        val scrollState = rememberScrollState()
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 620.dp)
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Backup & Activity",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(8.dp))
                FilledTonalButton(
                    onClick = onHeaderAction,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.height(34.dp)
                ) {
                    Text(headerActionLabel, style = MaterialTheme.typography.labelMedium)
                }
            }

            // Identical 2x2 tinted-outline Quick Actions grid
            val quickRows = listOf(
                listOf(
                    QuickActionSlot(
                        label = primaryActionLabel,
                        icon = if (primaryActionIsSync) Icons.Filled.CloudSync else Icons.Filled.CloudUpload,
                        tint = Color(0xFF00BFA6),
                        enabled = primaryActionEnabled,
                        onClick = onPrimaryAction
                    ),
                    QuickActionSlot(
                        label = "Pick media",
                        icon = Icons.Filled.AddPhotoAlternate,
                        tint = Color(0xFF2563EB),
                        enabled = true,
                        onClick = onPickMedia
                    )
                ),
                listOf(
                    QuickActionSlot(
                        label = "Pick files",
                        icon = Icons.Filled.AttachFile,
                        tint = Color(0xFF7C3AED),
                        enabled = true,
                        onClick = onPickFiles
                    ),
                    QuickActionSlot(
                        label = "Add folder",
                        icon = Icons.Filled.FolderCopy,
                        tint = Color(0xFFF59E0B),
                        enabled = true,
                        onClick = onAddFolder
                    )
                )
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                quickRows.forEach { rowActions ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowActions.forEach { action ->
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(72.dp)
                                    .colorOsSpringPress(0.95f)
                                    .clickable(enabled = action.enabled, role = Role.Button, onClick = action.onClick),
                                shape = RoundedCornerShape(18.dp),
                                color = auroraCardColor(),
                                border = BorderStroke(
                                    1.dp,
                                    action.tint.copy(alpha = if (action.enabled) 0.42f else 0.16f)
                                )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(action.tint.copy(alpha = 0.16f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = action.icon,
                                            contentDescription = action.label,
                                            tint = if (action.enabled) action.tint else action.tint.copy(alpha = 0.4f),
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        text = action.label,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = if (action.enabled) {
                                            MaterialTheme.colorScheme.onSurface
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Live transfer / backup progress strip
            if (liveStrip != null) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = auroraCardColor(),
                    border = BorderStroke(1.dp, liveStrip.accentColor.copy(alpha = 0.45f))
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = liveStrip.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = liveStrip.accentColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = liveStrip.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            FilledTonalButton(
                                onClick = liveStrip.onPauseResume,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier.height(32.dp)
                            ) {
                                Text(liveStrip.pauseResumeLabel, style = MaterialTheme.typography.labelMedium)
                            }
                            Spacer(Modifier.width(6.dp))
                            FilledTonalIconButton(
                                onClick = liveStrip.onCancel,
                                colors = IconButtonDefaults.filledTonalIconButtonColors(
                                    containerColor = MaterialTheme.colorScheme.errorContainer,
                                    contentColor = MaterialTheme.colorScheme.onErrorContainer
                                ),
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = liveStrip.cancelContentDescription,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        LiquidGlassProgressBar(
                            progress = { liveStrip.progress.coerceIn(0f, 1f) },
                            color = liveStrip.accentColor,
                            height = 5.dp,
                            active = !liveStrip.isPaused
                        )
                    }
                }
            }

            if (secondaryLinkLabel != null && onSecondaryLink != null) {
                SheetLinkRow(label = secondaryLinkLabel, onClick = onSecondaryLink)
            }
            if (extraLinkLabel != null && onExtraLink != null) {
                SheetLinkRow(label = extraLinkLabel, onClick = onExtraLink)
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "RECENT ACTIVITY",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        letterSpacing = 1.sp
                    )
                    if (recentItems.isNotEmpty() && activityActionLabel != null && onActivityAction != null) {
                        Text(
                            text = activityActionLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(role = Role.Button, onClick = onActivityAction)
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                if (recentItems.isEmpty()) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = auroraCardColor(),
                        border = auroraBorder()
                    ) {
                        Text(
                            text = emptyActivityMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp)
                        )
                    }
                } else {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = auroraCardColor(),
                        border = auroraBorder()
                    ) {
                        Column {
                            val shown = recentItems.take(8)
                            shown.forEachIndexed { idx, item ->
                                val (statusIcon, statusTint) = when (item.status) {
                                    BackupActivityStatus.COMPLETED -> Icons.Filled.CheckCircle to Color(0xFF10B981)
                                    BackupActivityStatus.RUNNING -> Icons.Filled.CloudUpload to MaterialTheme.colorScheme.primary
                                    BackupActivityStatus.PAUSED -> Icons.Filled.Pause to Color(0xFFF59E0B)
                                    BackupActivityStatus.FAILED -> Icons.Outlined.ErrorOutline to MaterialTheme.colorScheme.error
                                    BackupActivityStatus.QUEUED -> Icons.Filled.History to MaterialTheme.colorScheme.onSurfaceVariant
                                    BackupActivityStatus.CANCELLED -> Icons.Filled.Close to MaterialTheme.colorScheme.onSurfaceVariant
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(role = Role.Button, onClick = item.onClick)
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(statusTint.copy(alpha = 0.14f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = statusIcon,
                                            contentDescription = null,
                                            tint = statusTint,
                                            modifier = Modifier.size(17.dp)
                                        )
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.title,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = item.subtitle,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                if (idx < shown.lastIndex) {
                                    HorizontalDivider(
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f),
                                        modifier = Modifier.padding(horizontal = 12.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private data class QuickActionSlot(
    val label: String,
    val icon: ImageVector,
    val tint: Color,
    val enabled: Boolean,
    val onClick: () -> Unit
)

@Composable
private fun SheetLinkRow(
    label: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary
        )
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp)
        )
    }
}
