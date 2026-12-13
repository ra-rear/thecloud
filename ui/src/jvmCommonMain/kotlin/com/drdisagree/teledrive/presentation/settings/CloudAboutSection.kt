package com.drdisagree.teledrive.presentation.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.drdisagree.teledrive.domain.model.UserPreferences
import com.drdisagree.teledrive.domain.repository.SettingsRepository
import com.drdisagree.teledrive.presentation.common.Formatters
import org.koin.compose.koinInject
import com.drdisagree.teledrive.presentation.components.LiquidGlassProgressBar
import com.drdisagree.teledrive.presentation.components.colorOsSpringPress
import com.drdisagree.teledrive.presentation.components.glass.GlassModalBottomSheet
import com.drdisagree.teledrive.presentation.components.glass.GlassModalCard
import com.drdisagree.teledrive.presentation.platform.AppUpdaterController
import com.drdisagree.teledrive.presentation.platform.CloudAppUpdateUiState
import com.drdisagree.teledrive.presentation.platform.CloudUpdatePhase
import com.drdisagree.teledrive.presentation.platform.LocalAppUpdater
import com.drdisagree.teledrive.presentation.platform.LocalAppVersion
import com.drdisagree.teledrive.presentation.theme.ColorOsStyle
import com.drdisagree.teledrive.presentation.theme.LocalFlowCustomization
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

object CloudRepoLinks {
    const val PACKAGE_ID = "com.thecloud"
    const val REPO_URL = "https://github.com/ra-rear/thecloud"
    const val ISSUES_URL = "https://github.com/ra-rear/thecloud/issues"
    const val TELEGRAM_SUPPORT_URL = "https://t.me/thecloudofficial"
    const val RELEASES_PAGE_URL = "https://github.com/ra-rear/thecloud/releases"
    const val RELEASES_API_URL = "https://api.github.com/repos/ra-rear/thecloud/releases?per_page=8"
    const val TELEDRIVE_URL = "https://github.com/Mahmud0808/TeleDrive"
    const val LUMEN_URL = "https://github.com/Reiux/lumen-android"
    const val MEETUBE_URL = "https://github.com/yashoncode/meetube"
    const val TDLIB_URL = "https://core.telegram.org/tdlib"
}

@Serializable
private data class GitHubReleaseAssetDto(
    val name: String = "",
    val size: Long = 0L,
    @SerialName("browser_download_url") val downloadUrl: String = ""
)

@Serializable
private data class GitHubReleaseDto(
    @SerialName("tag_name") val tagName: String = "",
    val name: String = "",
    val body: String = "",
    val draft: Boolean = false,
    val prerelease: Boolean = false,
    @SerialName("html_url") val htmlUrl: String = "",
    val assets: List<GitHubReleaseAssetDto> = emptyList()
)

sealed interface CloudUpdateState {
    data object Idle : CloudUpdateState
    data object Checking : CloudUpdateState
    data class UpToDate(
        val latestTag: String,
        val releaseUrl: String,
        val isPrerelease: Boolean
    ) : CloudUpdateState

    data class UpdateAvailable(
        val latestTag: String,
        val releaseName: String,
        val releaseNotes: String,
        val releaseUrl: String,
        val apkDownloadUrl: String?,
        val apkSizeBytes: Long?,
        val isPrerelease: Boolean
    ) : CloudUpdateState

    data class Failed(val message: String) : CloudUpdateState
}

object CloudUpdater {
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun checkLatestRelease(currentVersion: String): CloudUpdateState = withContext(Dispatchers.IO) {
        try {
            val conn = (URL(CloudRepoLinks.RELEASES_API_URL).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 10_000
                readTimeout = 10_000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "TheCloud-Android-Updater")
            }
            val code = conn.responseCode
            val payload = (if (code in 200..299) conn.inputStream else conn.errorStream)
                ?.bufferedReader()
                ?.use { it.readText() }
                .orEmpty()
            conn.disconnect()

            if (code !in 200..299) {
                return@withContext CloudUpdateState.Failed("GitHub returned HTTP $code")
            }

            val releases = json.decodeFromString<List<GitHubReleaseDto>>(payload)
                .filter { !it.draft && it.tagName.isNotBlank() }
            if (releases.isEmpty()) {
                return@withContext CloudUpdateState.UpToDate(
                    latestTag = currentVersion,
                    releaseUrl = CloudRepoLinks.RELEASES_PAGE_URL,
                    isPrerelease = false
                )
            }

            val latest = releases.maxWithOrNull { a, b ->
                compareSemver(a.tagName, b.tagName)
            } ?: releases.first()

            val releaseUrl = latest.htmlUrl.ifBlank { CloudRepoLinks.RELEASES_PAGE_URL }
            val apkAsset = latest.assets.firstOrNull { it.name.endsWith(".apk", ignoreCase = true) }

            if (compareSemver(latest.tagName, currentVersion) > 0) {
                CloudUpdateState.UpdateAvailable(
                    latestTag = latest.tagName,
                    releaseName = latest.name.ifBlank { latest.tagName },
                    releaseNotes = latest.body.trim(),
                    releaseUrl = releaseUrl,
                    apkDownloadUrl = apkAsset?.downloadUrl?.takeIf { it.isNotBlank() },
                    apkSizeBytes = apkAsset?.size?.takeIf { it > 0L },
                    isPrerelease = latest.prerelease
                )
            } else {
                CloudUpdateState.UpToDate(
                    latestTag = latest.tagName,
                    releaseUrl = releaseUrl,
                    isPrerelease = latest.prerelease
                )
            }
        } catch (t: Throwable) {
            CloudUpdateState.Failed(t.message ?: "Unable to reach GitHub")
        }
    }

    fun compareSemver(a: String, b: String): Int {
        val partsA = normalizeParts(a)
        val partsB = normalizeParts(b)
        val len = maxOf(partsA.size, partsB.size)
        for (i in 0 until len) {
            val va = partsA.getOrElse(i) { 0 }
            val vb = partsB.getOrElse(i) { 0 }
            if (va != vb) return va.compareTo(vb)
        }
        return 0
    }

    private fun normalizeParts(version: String): List<Int> =
        version.trim()
            .removePrefix("v")
            .removePrefix("V")
            .substringBefore('-')
            .substringBefore('+')
            .split('.')
            .map { seg -> seg.filter(Char::isDigit).toIntOrNull() ?: 0 }

    /** Turns Markdown release bodies into short, plain-language bullets for everyday users. */
    fun simplifyReleaseNotes(rawBody: String): List<String> {
        if (rawBody.isBlank()) {
            return listOf("Bug fixes, smoother animations, and performance improvements.")
        }
        val cleaned = rawBody
            .replace("\r\n", "\n")
            .lines()
            .mapNotNull { rawLine ->
                var line = rawLine.trim()
                if (line.isBlank()) return@mapNotNull null
                if (line.startsWith("#")) return@mapNotNull null
                if (line.startsWith("---") || line.startsWith(">") || line.startsWith("```")) return@mapNotNull null
                line = line.removePrefix("- ").removePrefix("* ").removePrefix("• ").trim()
                // Strip Markdown emphasis, links [text](url) -> text, inline code backticks
                line = line.replace(Regex("\\[([^\\]]+)]\\([^)]+\\)"), "$1")
                    .replace("**", "")
                    .replace("__", "")
                    .replace("`", "")
                    .trim()
                if (line.length < 4) null else line
            }
        return cleaned.ifEmpty {
            listOf("Bug fixes, smoother animations, and performance improvements.")
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CloudAboutSection(
    modifier: Modifier = Modifier,
    settingsRepository: SettingsRepository = koinInject()
) {
    val appVersion = LocalAppVersion.current
    val appName = LocalFlowCustomization.current.resolvedAppName("The Cloud")
    val uriHandler = LocalUriHandler.current
    val scope = rememberCoroutineScope()
    val prefs by settingsRepository.preferences.collectAsState(initial = UserPreferences())
    val updater = LocalAppUpdater.current
    val updaterState = updater?.state?.collectAsState()?.value
    var updateState by remember { mutableStateOf<CloudUpdateState>(CloudUpdateState.Idle) }
    var popupUpdate by remember { mutableStateOf<CloudUpdateState.UpdateAvailable?>(null) }

    val triggerCheck: () -> Unit = {
        if (updater != null) {
            updater.checkNow(openSheet = true)
        } else if (updateState !is CloudUpdateState.Checking) {
            updateState = CloudUpdateState.Checking
            scope.launch {
                val result = CloudUpdater.checkLatestRelease(appVersion)
                updateState = result
                settingsRepository.update { it.copy(lastUpdateCheckAt = System.currentTimeMillis()) }
                if (result is CloudUpdateState.UpdateAvailable) {
                    popupUpdate = result
                }
            }
        }
    }

    popupUpdate?.let { available ->
        CloudUpdatePopupDialog(
            update = available,
            onDownloadApk = { url -> uriHandler.openUri(url) },
            onOpenRelease = { url -> uriHandler.openUri(url) },
            onSkipVersion = {
                scope.launch {
                    settingsRepository.update { it.copy(skippedUpdateVersion = available.latestTag) }
                }
                popupUpdate = null
            },
            onDismiss = { popupUpdate = null }
        )
    }

    Column(modifier = modifier.fillMaxWidth()) {
        // Modern Hero App Identity Card
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            shape = RoundedCornerShape(24.dp),
            color = ColorOsStyle.cardContainerColor(MaterialTheme.colorScheme.surfaceContainer),
            border = ColorOsStyle.glassBorder(emphasized = true)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Cloud,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = appName,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Unified encrypted cloud & photos hub",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AboutBadge(text = "v$appVersion", emphasized = true)
                    AboutBadge(text = CloudRepoLinks.PACKAGE_ID)
                    AboutBadge(text = "Android 10–17")
                    AboutBadge(text = "Apache-2.0")
                }
            }
        }

        // GitHub Updater Check Group (MeeTube-inspired live sheet updater on Android)
        SettingsGroup("Updates") {
            add {
                val (subtitleText, trailingIcon, isChecking, isError) = if (updaterState != null) {
                    when (updaterState.phase) {
                        CloudUpdatePhase.IDLE ->
                            Quad("Current: v$appVersion · Tap to check ra-rear/thecloud", null, false, false)
                        CloudUpdatePhase.CHECKING ->
                            Quad("Checking GitHub releases...", null, true, false)
                        CloudUpdatePhase.UP_TO_DATE ->
                            Quad("You're on the latest version (${updaterState.latestTag ?: "v$appVersion"})", Icons.Rounded.CheckCircle, false, false)
                        CloudUpdatePhase.AVAILABLE ->
                            Quad("New update ${updaterState.latestTag} available — tap to update", Icons.Rounded.Download, false, false)
                        CloudUpdatePhase.DOWNLOADING ->
                            Quad("Downloading ${updaterState.latestTag}...", null, true, false)
                        CloudUpdatePhase.READY ->
                            Quad("Update ${updaterState.latestTag} downloaded — tap to install", Icons.Rounded.SystemUpdate, false, false)
                        CloudUpdatePhase.CHECK_FAILED, CloudUpdatePhase.DOWNLOAD_FAILED ->
                            Quad(updaterState.errorDetail ?: "Unable to check updates", Icons.Rounded.Info, false, true)
                    }
                } else {
                    when (val s = updateState) {
                        CloudUpdateState.Idle ->
                            Quad("Current: v$appVersion · Tap to check ra-rear/thecloud", null, false, false)
                        CloudUpdateState.Checking ->
                            Quad("Checking GitHub releases...", null, true, false)
                        is CloudUpdateState.UpToDate ->
                            Quad("Up to date (${s.latestTag}${if (s.isPrerelease) " pre-release" else ""})", Icons.Rounded.CheckCircle, false, false)
                        is CloudUpdateState.UpdateAvailable ->
                            Quad("New version ${s.latestTag} available", Icons.Rounded.Download, false, false)
                        is CloudUpdateState.Failed ->
                            Quad(s.message, Icons.Rounded.Info, false, true)
                    }
                }

                SettingsClickRow(
                    title = "Check for updates",
                    subtitle = subtitleText,
                    icon = Icons.Rounded.SystemUpdate,
                    onClick = triggerCheck,
                    trailing = {
                        when {
                            isChecking -> {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp
                                )
                            }
                            trailingIcon != null -> {
                                Icon(
                                    imageVector = trailingIcon,
                                    contentDescription = null,
                                    tint = if (isError) {
                                        MaterialTheme.colorScheme.error
                                    } else {
                                        MaterialTheme.colorScheme.primary
                                    },
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                )
            }
            add {
                SettingsSwitchRow(
                    title = "Auto-detect updates",
                    subtitle = "Automatically check GitHub releases on startup and show update sheet",
                    checked = updaterState?.autoCheckEnabled ?: prefs.updateCheckEnabled,
                    onChange = { enabled ->
                        updater?.setAutoCheckEnabled(enabled)
                        scope.launch {
                            settingsRepository.update { it.copy(updateCheckEnabled = enabled) }
                        }
                    }
                )
            }
        }

        AnimatedVisibility(visible = updateState is CloudUpdateState.UpdateAvailable) {
            val available = updateState as? CloudUpdateState.UpdateAvailable
            if (available != null) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    border = ColorOsStyle.glassBorder(emphasized = true)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "${available.releaseName}${if (available.isPrerelease) " · Pre-release" else ""}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (available.releaseNotes.isNotBlank()) {
                            Text(
                                text = available.releaseNotes.take(420),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 8,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            available.apkDownloadUrl?.let { apkUrl ->
                                Button(
                                    onClick = { uriHandler.openUri(apkUrl) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        Icons.Rounded.Download,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    val sizeLabel = available.apkSizeBytes?.let { " (${Formatters.bytes(it)})" }.orEmpty()
                                    Text("Download APK$sizeLabel", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            FilledTonalButton(
                                onClick = { popupUpdate = available }
                            ) {
                                Text("Changelog")
                            }
                            FilledTonalButton(
                                onClick = { uriHandler.openUri(available.releaseUrl) }
                            ) {
                                Text("Release")
                            }
                        }
                    }
                }
            }
        }

        // Repository & Support Links
        SettingsGroup("Support, Ideas & Links") {
            add {
                SettingsClickRow(
                    title = "Telegram Support & Ideas Group",
                    subtitle = "t.me/thecloudofficial · Suggest ideas, share feedback & report bugs",
                    icon = Icons.Rounded.Forum,
                    onClick = { uriHandler.openUri(CloudRepoLinks.TELEGRAM_SUPPORT_URL) },
                    trailing = {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                )
            }
            add {
                SettingsClickRow(
                    title = "GitHub Issues & Feature Requests",
                    subtitle = "Report bugs or propose improvements on GitHub Issues",
                    icon = Icons.Rounded.BugReport,
                    onClick = { uriHandler.openUri(CloudRepoLinks.ISSUES_URL) },
                    trailing = {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                )
            }
            add {
                SettingsClickRow(
                    title = "GitHub Repository",
                    subtitle = CloudRepoLinks.REPO_URL,
                    icon = Icons.Rounded.Code,
                    onClick = { uriHandler.openUri(CloudRepoLinks.REPO_URL) },
                    trailing = {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                )
            }
            add {
                SettingsClickRow(
                    title = "Releases & Downloads",
                    subtitle = CloudRepoLinks.RELEASES_PAGE_URL,
                    icon = Icons.Rounded.Download,
                    onClick = { uriHandler.openUri(CloudRepoLinks.RELEASES_PAGE_URL) },
                    trailing = {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                )
            }
            add {
                SettingsClickRow(
                    title = "Open Source License",
                    subtitle = "Apache License 2.0",
                    icon = Icons.Rounded.Gavel,
                    onClick = { uriHandler.openUri(CloudRepoLinks.REPO_URL) }
                )
            }
        }

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            shape = RoundedCornerShape(18.dp),
            color = ColorOsStyle.subtleCardColor(MaterialTheme.colorScheme.surfaceContainerLow),
            border = ColorOsStyle.glassBorder()
        ) {
            Text(
                text = "Have an idea or spotted a bug? Please suggest your ideas and report bugs in our Telegram support group (t.me/thecloudofficial) or on GitHub Issues.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(14.dp)
            )
        }

        // Credits: TeleDrive & Lumen ONLY
        SettingsGroup("Credits & Acknowledgments") {
            add {
                SettingsClickRow(
                    title = "TeleDrive",
                    subtitle = "Mahmud0808/TeleDrive · Unlimited cloud drive, gallery & TDLib encryption core",
                    icon = Icons.Rounded.Favorite,
                    onClick = { uriHandler.openUri(CloudRepoLinks.TELEDRIVE_URL) },
                    trailing = {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                )
            }
            add {
                SettingsClickRow(
                    title = "Lumen",
                    subtitle = "Reiux/lumen-android · G-photos backup engine, album sync & upload worker",
                    icon = Icons.Rounded.Favorite,
                    onClick = { uriHandler.openUri(CloudRepoLinks.LUMEN_URL) },
                    trailing = {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                )
            }
            add {
                SettingsClickRow(
                    title = "MeeTube",
                    subtitle = "yashoncode/meetube · Liquid Glass UI design & in-app update sheet flow",
                    icon = Icons.Rounded.Favorite,
                    onClick = { uriHandler.openUri(CloudRepoLinks.MEETUBE_URL) },
                    trailing = {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                )
            }
            add {
                SettingsClickRow(
                    title = "TDLib",
                    subtitle = "Telegram Database Library · Cross-platform encrypted transport",
                    icon = Icons.Rounded.Favorite,
                    onClick = { uriHandler.openUri(CloudRepoLinks.TDLIB_URL) },
                    trailing = {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                )
            }
        }
    }
}

@Composable
private fun AboutBadge(text: String, emphasized: Boolean = false) {
    Surface(
        shape = RoundedCornerShape(50),
        color = if (emphasized) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            ColorOsStyle.subtleCardColor(MaterialTheme.colorScheme.surfaceContainerHigh)
        },
        border = ColorOsStyle.glassBorder(emphasized = emphasized)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (emphasized) FontWeight.Bold else FontWeight.Medium,
            color = if (emphasized) {
                MaterialTheme.colorScheme.onPrimaryContainer
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}

/**
 * Standalone blurred Liquid Glass About dialog for G-photos / modal contexts.
 */
@Composable
fun CloudAboutDialog(onDismiss: () -> Unit) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = true,
            usePlatformDefaultWidth = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 16.dp, vertical = 20.dp),
            contentAlignment = Alignment.Center
        ) {
            GlassModalCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .fillMaxHeight(0.90f),
                cornerRadius = 28.dp,
                showSheen = true
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "About & Updates",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.colorOsSpringPress(0.92f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Close"
                            )
                        }
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                            .padding(bottom = 16.dp)
                    ) {
                        CloudAboutSection()
                    }
                }
            }
        }
    }
}

/**
 * Blurred Liquid Glass Update Available popup showing release tag, changelog & actions.
 */
@Composable
fun CloudUpdatePopupDialog(
    update: CloudUpdateState.UpdateAvailable,
    onDownloadApk: (String) -> Unit,
    onOpenRelease: (String) -> Unit,
    onSkipVersion: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = true,
            usePlatformDefaultWidth = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 20.dp, vertical = 24.dp),
            contentAlignment = Alignment.Center
        ) {
            GlassModalCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp),
                cornerRadius = 28.dp,
                showSheen = true
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SystemUpdate,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                            Column {
                                Text(
                                    text = "Update Available",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = buildString {
                                        append(update.releaseName)
                                        if (update.isPrerelease) append(" · Pre-release")
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.colorOsSpringPress(0.92f)
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close")
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = ColorOsStyle.subtleCardColor(MaterialTheme.colorScheme.surfaceContainerLow),
                        border = ColorOsStyle.glassBorder(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(14.dp)
                        ) {
                            Text(
                                text = "What's New in ${update.latestTag}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = update.releaseNotes.ifBlank { "Bug fixes, performance and stability improvements." },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        update.apkDownloadUrl?.let { apkUrl ->
                            Button(
                                onClick = { onDownloadApk(apkUrl) },
                                modifier = Modifier
                                    .weight(1f)
                                    .colorOsSpringPress(0.95f)
                            ) {
                                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                val sizeLabel = update.apkSizeBytes?.let { " (${Formatters.bytes(it)})" }.orEmpty()
                                Text("Update$sizeLabel", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        OutlinedButton(
                            onClick = { onOpenRelease(update.releaseUrl) },
                            modifier = Modifier.colorOsSpringPress(0.95f)
                        ) {
                            Text("GitHub")
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (onSkipVersion != null) {
                            TextButton(onClick = onSkipVersion) {
                                Text("Skip ${update.latestTag}")
                            }
                        } else {
                            Spacer(Modifier.width(1.dp))
                        }
                        TextButton(onClick = onDismiss) {
                            Text("Later")
                        }
                    }
                }
            }
        }
    }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

/**
 * MeeTube-style Liquid Glass Update Bottom Sheet (`MobileUpdateActivity` + `sheet_mobile_update.xml` port):
 * shows Checking / Up to date / Available (with multi-version simple bullets) / Downloading (with MB counter & Cancel) /
 * Ready (Install) / Unknown-apps permission guidance / Download or Check failed recovery.
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun CloudUpdateBottomSheet(
    state: CloudAppUpdateUiState,
    controller: AppUpdaterController
) {
    if (!state.sheetVisible) return

    val latestTag = state.latestTag.orEmpty()
    val appName = LocalFlowCustomization.current.resolvedAppName("The Cloud")
    val scrollState = rememberScrollState()

    val headerTitle: String
    val subtitle: String
    var message: String? = null
    var showNotes = false
    var showIndeterminate = false
    var downloadProgress: Float? = null
    var progressLabel: String? = null
    var secondaryText: String? = null
    var onSecondary: (() -> Unit)? = null
    var primaryText: String? = null
    var primaryEnabled = true
    var onPrimary: (() -> Unit)? = null
    var showDontAsk = false

    when {
        state.needsInstallPermission -> {
            headerTitle = "Allow app installs"
            subtitle = "$appName $latestTag"
            message = "Android needs permission for The Cloud to install updates. Open settings, turn on \"Allow from this source\", then come back."
            secondaryText = "Not now"
            onSecondary = { controller.dismissPermissionPrompt() }
            primaryText = "Open settings"
            onPrimary = { controller.requestInstallPermission() }
        }
        state.installerMissing -> {
            headerTitle = "Installer couldn't open"
            subtitle = "$appName $latestTag"
            message = "Download the APK directly from GitHub or try opening the installer again."
            secondaryText = "GitHub"
            onSecondary = { controller.openReleasePage(state.releaseUrl) }
            primaryText = "Try again"
            onPrimary = { controller.installApk() }
        }
        else -> when (state.phase) {
            CloudUpdatePhase.IDLE, CloudUpdatePhase.CHECKING -> {
                headerTitle = "Checking for updates"
                subtitle = "Current version ${state.installedVersion}"
                showIndeterminate = true
            }
            CloudUpdatePhase.UP_TO_DATE -> {
                headerTitle = "You're up to date"
                subtitle = "Version ${state.installedVersion}"
                showNotes = state.releases.isNotEmpty()
                primaryText = "Done"
                onPrimary = { controller.dismissSheet() }
            }
            CloudUpdatePhase.CHECK_FAILED -> {
                headerTitle = "Couldn't check for updates"
                subtitle = "Version ${state.installedVersion}"
                message = state.errorDetail ?: "Check your internet connection and try again."
                secondaryText = "Not now"
                onSecondary = { controller.dismissSheet() }
                primaryText = "Try again"
                onPrimary = { controller.checkNow(openSheet = true) }
            }
            CloudUpdatePhase.AVAILABLE -> {
                headerTitle = "Update available"
                val sizeLabel = state.apkSizeBytes?.let { " · ${Formatters.bytes(it)}" }.orEmpty()
                subtitle = "$appName $latestTag$sizeLabel"
                if (state.isMeteredNetwork) {
                    message = "You're on a metered network (mobile data). Extra charges may apply."
                }
                showNotes = true
                secondaryText = "Later"
                onSecondary = { controller.dismissSheet() }
                primaryText = "Update"
                onPrimary = { controller.startDownload() }
                showDontAsk = state.openedByAutoPrompt
            }
            CloudUpdatePhase.DOWNLOADING -> {
                headerTitle = if (state.cancelling) "Cancelling..." else "Downloading update"
                subtitle = "$appName $latestTag"
                if (state.totalBytes > 0L) {
                    downloadProgress = (state.downloadedBytes.toFloat() / state.totalBytes).coerceIn(0f, 1f)
                    progressLabel = "${Formatters.bytes(state.downloadedBytes)} of ${Formatters.bytes(state.totalBytes)}"
                } else {
                    showIndeterminate = true
                    progressLabel = Formatters.bytes(state.downloadedBytes)
                }
                showNotes = true
                secondaryText = "Cancel"
                primaryEnabled = !state.cancelling
                onSecondary = { controller.cancelDownload() }
            }
            CloudUpdatePhase.DOWNLOAD_FAILED -> {
                headerTitle = "Download failed"
                subtitle = "$appName $latestTag"
                message = "The update download couldn't finish. You can try again or open GitHub."
                showNotes = true
                secondaryText = "GitHub"
                onSecondary = { controller.openReleasePage(state.releaseUrl) }
                primaryText = "Try again"
                onPrimary = { controller.startDownload() }
            }
            CloudUpdatePhase.READY -> {
                headerTitle = "Update ready"
                subtitle = "$appName $latestTag"
                showNotes = true
                secondaryText = "Later"
                onSecondary = { controller.dismissSheet() }
                primaryText = "Install"
                onPrimary = { controller.installApk() }
            }
        }
    }

    GlassModalBottomSheet(
        onDismissRequest = { controller.dismissSheet() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SystemUpdate,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = headerTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (showIndeterminate) {
                LiquidGlassProgressBar(modifier = Modifier.fillMaxWidth())
            } else if (downloadProgress != null) {
                LiquidGlassProgressBar(
                    progress = { downloadProgress },
                    modifier = Modifier.fillMaxWidth()
                )
            }
            progressLabel?.let { lbl ->
                Text(
                    text = lbl,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Cap notes scroll height just like MeeTube's MaxHeightScrollView so action buttons never go off-screen
            if (message != null || (showNotes && state.releases.isNotEmpty())) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = ColorOsStyle.subtleCardColor(MaterialTheme.colorScheme.surfaceContainerLow),
                    border = ColorOsStyle.glassBorder(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(scrollState)
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        message?.let { msg ->
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (showNotes) {
                            state.releases.forEachIndexed { idx, rel ->
                                if (idx > 0) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                                }
                                Text(
                                    text = if (state.phase == CloudUpdatePhase.UP_TO_DATE) {
                                        "Version ${rel.versionTag}"
                                    } else {
                                        "What's new in ${rel.versionTag}"
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                rel.bullets.forEach { bullet ->
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .padding(top = 7.dp)
                                                .size(5.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.75f))
                                        )
                                        Text(
                                            text = bullet,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                            TextButton(
                                onClick = { controller.openReleasePage(state.releaseUrl) },
                                modifier = Modifier.align(Alignment.Start)
                            ) {
                                Text("View on GitHub")
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.End
            ) {
                if (showDontAsk) {
                    TextButton(
                        onClick = { controller.dontAskAgain() },
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterStart) {
                            Text("Don't ask again", maxLines = 1)
                        }
                    }
                }
                if (secondaryText != null && onSecondary != null) {
                    TextButton(
                        enabled = primaryEnabled,
                        onClick = onSecondary,
                        modifier = Modifier.padding(end = 6.dp)
                    ) {
                        Text(secondaryText)
                    }
                }
                if (primaryText != null && onPrimary != null) {
                    Button(
                        onClick = onPrimary,
                        modifier = Modifier.colorOsSpringPress(0.95f)
                    ) {
                        Text(primaryText)
                    }
                }
            }
        }
    }
}
