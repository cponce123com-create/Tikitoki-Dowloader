package com.tikitoki.downloader

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.tikitoki.downloader.data.AppRelease
import com.tikitoki.downloader.data.AppUpdater
import com.tikitoki.downloader.data.DiagnosticHistory
import com.tikitoki.downloader.ui.TechMuted
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException

/** Checks for a new Baja.pe when the app opens and offers its APK. "Más tarde" waits two days. */
@Suppress("ktlint:standard:function-naming")
@Composable
internal fun AppUpdateNotice() {
    val context = LocalContext.current
    val release by AppUpdater.available.collectAsState()
    var visible by remember { mutableStateOf(!AppUpdater.snoozed(context)) }
    LaunchedEffect(Unit) { withContext(Dispatchers.IO) { AppUpdater.checkQuietly(context) } }
    val found = release
    if (found != null && visible) {
        AppUpdateDialog(
            found,
            onDownload = {
                AppUpdater.snooze(context)
                visible = false
                openDownload(context, found)
            },
            onLater = {
                AppUpdater.snooze(context)
                visible = false
            },
        )
    }
}

@Suppress("ktlint:standard:function-naming")
@Composable
internal fun AppUpdateDialog(
    release: AppRelease,
    onDownload: () -> Unit,
    onLater: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onLater,
        title = { Text(stringResource(R.string.app_update_title, release.version)) },
        text = { Text(stringResource(R.string.app_update_body)) },
        confirmButton = { Button(onClick = onDownload) { Text(stringResource(R.string.app_update_download)) } },
        dismissButton = { TextButton(onClick = onLater) { Text(stringResource(R.string.app_update_later)) } },
    )
}

private enum class AppCheck { IDLE, RUNNING, CURRENT, FAILED }

/** Manual check in Settings. */
@Suppress("ktlint:standard:function-naming")
@Composable
internal fun AppUpdateSettings() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val release by AppUpdater.available.collectAsState()
    var state by remember { mutableStateOf(AppCheck.IDLE) }
    val found = release
    if (found != null) {
        Text(stringResource(R.string.app_update_title, found.version))
        Button(onClick = { openDownload(context, found) }) { Text(stringResource(R.string.app_update_download)) }
        return
    }
    val status =
        when (state) {
            AppCheck.IDLE -> null
            AppCheck.RUNNING -> R.string.app_update_checking
            AppCheck.CURRENT -> R.string.app_update_current
            AppCheck.FAILED -> R.string.analysis_error_network
        }
    if (status != null) Text(stringResource(status), color = TechMuted)
    OutlinedButton(
        enabled = state != AppCheck.RUNNING,
        onClick = {
            state = AppCheck.RUNNING
            scope.launch { state = checkNow(context) }
        },
    ) {
        Text(stringResource(R.string.app_update_search))
    }
}

private suspend fun checkNow(context: Context): AppCheck =
    withContext(Dispatchers.IO) {
        try {
            AppUpdater.check(context, force = true)
            AppCheck.CURRENT
        } catch (e: IOException) {
            DiagnosticHistory.record(context, e.message)
            AppCheck.FAILED
        }
    }

/** The browser downloads the APK; Android installs it over the current app, keeping its data. */
private fun openDownload(
    context: Context,
    release: AppRelease,
) {
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(release.url)))
    } catch (e: ActivityNotFoundException) {
        DiagnosticHistory.record(context, e.message)
        Toast.makeText(context, R.string.app_update_no_browser, Toast.LENGTH_LONG).show()
    }
}
