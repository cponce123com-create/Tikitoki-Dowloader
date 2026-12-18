package com.tikitoki.downloader

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource

/** Shown once after the app closed unexpectedly, so the user can pass the report along. */
@Suppress("ktlint:standard:function-naming")
@Composable
internal fun CrashReportDialog(
    report: String,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.crash_title)) },
        text = { Text(stringResource(R.string.crash_message)) },
        confirmButton = {
            Button(
                onClick = {
                    copyReport(context, report)
                    onDismiss()
                },
            ) {
                Text(stringResource(R.string.crash_copy))
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text(stringResource(R.string.crash_close)) }
        },
    )
}

private fun copyReport(
    context: Context,
    report: String,
) {
    val clipboard = context.getSystemService(ClipboardManager::class.java) ?: return
    clipboard.setPrimaryClip(ClipData.newPlainText("Informe de cierre de Baja.pe", report))
    Toast.makeText(context, R.string.crash_copied, Toast.LENGTH_SHORT).show()
}
