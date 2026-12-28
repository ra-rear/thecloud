package com.drdisagree.teledrive.presentation

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.drdisagree.teledrive.presentation.settings.CloudRepoLinks

/**
 * Tracks whether the one-time "Join The Cloud Telegram support channel" pop-up has been shown
 * for the currently installed app version code.
 */
object TelegramSupportPromptPrefs {
    private const val PREFS_NAME = "update_prompts"
    private const val KEY_LAST_SUPPORT_PROMPT_VERSION = "last_support_prompt_version_code"

    fun currentVersionCode(context: Context): Long = runCatching {
        val info = context.packageManager.getPackageInfo(context.packageName, 0)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            info.longVersionCode
        } else {
            @Suppress("DEPRECATION")
            info.versionCode.toLong()
        }
    }.getOrDefault(0L)

    fun currentVersionName(context: Context): String = runCatching {
        context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty()
    }.getOrDefault("")

    fun shouldShow(context: Context): Boolean {
        val current = currentVersionCode(context)
        if (current <= 0L) return false
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getLong(KEY_LAST_SUPPORT_PROMPT_VERSION, 0L) < current
    }

    fun markSeen(context: Context) {
        val current = currentVersionCode(context)
        if (current <= 0L) return
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putLong(KEY_LAST_SUPPORT_PROMPT_VERSION, current)
            .apply()
    }
}

/**
 * Shown exactly once on the first launch after an app update, inviting the user to join
 * The Cloud official Telegram support channel.
 */
@Composable
fun TelegramSupportUpdateDialog(
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val versionName = TelegramSupportPromptPrefs.currentVersionName(context)

    // Persist as seen immediately upon showing so it never reappears even if the process exits.
    LaunchedEffect(Unit) {
        TelegramSupportPromptPrefs.markSeen(context)
    }

    AlertDialog(
        onDismissRequest = {
            TelegramSupportPromptPrefs.markSeen(context)
            onDismiss()
        },
        shape = RoundedCornerShape(28.dp),
        icon = {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Send,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(24.dp)
                )
            }
        },
        title = {
            Text(
                text = if (versionName.isNotBlank()) {
                    "Updated to v$versionName"
                } else {
                    "Join The Cloud Support"
                },
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Join our official Telegram support channel for updates, quick help, bug reports, and feature ideas.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "t.me/thecloudofficial",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    TelegramSupportPromptPrefs.markSeen(context)
                    onDismiss()
                    val intent = Intent(
                        Intent.ACTION_VIEW,
                        Uri.parse(CloudRepoLinks.TELEGRAM_SUPPORT_URL)
                    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    runCatching { context.startActivity(intent) }
                        .onFailure {
                            Toast.makeText(
                                context,
                                "Unable to open Telegram",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                },
                shape = CircleShape
            ) {
                Text("Join channel")
            }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    TelegramSupportPromptPrefs.markSeen(context)
                    onDismiss()
                }
            ) {
                Text("Not now")
            }
        }
    )
}
