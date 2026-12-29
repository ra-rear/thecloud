package com.drdisagree.teledrive.presentation.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.drdisagree.teledrive.presentation.components.glass.GlassAlertDialog

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun TypeToConfirmDialog(
    title: String,
    message: String,
    confirmHint: String,
    requiredText: String,
    confirmLabel: String,
    dismissLabel: String,
    mismatchMessage: String? = null,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    var typed by remember { mutableStateOf("") }
    val matches = typed.trim().equals(requiredText.trim(), ignoreCase = true)
    val showMismatch = typed.isNotEmpty() && !matches

    GlassAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            FocusRingHost {
                Column {
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(16.dp))
                    OutlinedTextField(
                        value = typed,
                        onValueChange = { typed = it },
                        label = { Text(confirmHint) },
                        supportingText = if (showMismatch && mismatchMessage != null) {
                            { Text(mismatchMessage) }
                        } else null,
                        singleLine = true,
                        isError = showMismatch,
                        modifier = Modifier.fillMaxWidth().dpadExit()
                    )
                }
            }
        },
        confirmButton = {
            FocusRingHost {
                Button(
                    onClick = onConfirm,
                    shapes = ButtonDefaults.shapes(),
                    enabled = matches,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) { Text(confirmLabel) }
            }
        },
        dismissButton = {
            FocusRingHost {
                OutlinedButton(
                    onClick = onDismiss,
                    shapes = ButtonDefaults.shapes()
                ) { Text(dismissLabel) }
            }
        }
    )
}
