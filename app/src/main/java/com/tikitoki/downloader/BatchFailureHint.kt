package com.tikitoki.downloader

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.tikitoki.downloader.ui.TechMuted

@Suppress("ktlint:standard:function-naming")
@Composable
internal fun BatchFailureHint(failed: Int) {
    if (failed > 0) Text("Puedes revisar el motivo y reintentar en Descargas.", color = TechMuted)
}
