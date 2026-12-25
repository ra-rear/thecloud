package com.drdisagree.teledrive.presentation

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Shown on the launch after a crash when a report file exists. Copy puts the whole
 * report on the clipboard; Share sends it as an attached .log file. Either action (or
 * Dismiss) consumes the report so the dialog does not nag on every launch.
 */
@Composable
fun CrashReportDialog(file: File, onConsumed: () -> Unit) {
    val context = LocalContext.current
    var text by remember(file) { mutableStateOf<String?>(null) }

    LaunchedEffect(file) {
        text = withContext(Dispatchers.IO) {
            runCatching { file.readText() }.getOrNull()
        }
    }

    fun consume() {
        runCatching { file.delete() }
        onConsumed()
    }

    AlertDialog(
        onDismissRequest = { consume() },
        title = { Text("The app crashed") },
        text = {
            Column {
                Text(
                    "Sorry about that. The crash report below helps diagnose the problem — " +
                        "please copy it or share it as a file with the developer."
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 300.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    Text(
                        text = text ?: "Loading report…",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp
                    )
                }
            }
        },
        confirmButton = {
            Row {
                TextButton(
                    onClick = {
                        val report = text
                        if (report != null) {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            clipboard.setPrimaryClip(ClipData.newPlainText("Crash report", report))
                            Toast.makeText(context, "Crash log copied", Toast.LENGTH_SHORT).show()
                        }
                        consume()
                    }
                ) {
                    Text("Copy")
                }
                TextButton(
                    onClick = {
                        shareCrashFile(context, file)
                        consume()
                    }
                ) {
                    Text("Share file")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = { consume() }) {
                Text("Dismiss")
            }
        }
    )
}

private fun shareCrashFile(context: Context, file: File) {
    runCatching {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Crash log ${file.name}")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share crash log"))
    }.onFailure {
        Toast.makeText(context, "Could not share crash log", Toast.LENGTH_SHORT).show()
    }
}
