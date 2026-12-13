package com.autospace.app

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalUriHandler
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.Serializable

data class NativeRelease(val platform: String, val versionCode: Int)

@Serializable
internal data class ReleaseInfo(val versionCode: Int, val versionName: String, val downloadUrl: String)

@Composable
internal fun ReleaseNotice(current: NativeRelease, language: Language) {
    var update by remember(current) { mutableStateOf<ReleaseInfo?>(null) }
    val uriHandler = LocalUriHandler.current

    LaunchedEffect(current) {
        try {
            update = ApiClient.getRelease(current.platform)?.takeIf {
                it.versionCode > current.versionCode && it.downloadUrl.startsWith("https://")
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Offline users can still open the app.
        }
    }

    val release = update ?: return
    val (title, download, later) = when (language) {
        Language.RUSSIAN -> Triple("Доступна новая версия", "Скачать", "Позже")
        Language.ENGLISH -> Triple("Update available", "Download", "Later")
        Language.SPANISH -> Triple("Actualización disponible", "Descargar", "Más tarde")
        Language.GERMAN -> Triple("Update verfügbar", "Herunterladen", "Später")
        Language.UKRAINIAN -> Triple("Доступна нова версія", "Завантажити", "Пізніше")
    }
    AlertDialog(
        onDismissRequest = { update = null },
        title = { Text(title) },
        text = { Text("AutoSpace ${release.versionName}") },
        confirmButton = {
            TextButton(onClick = { uriHandler.openUri(release.downloadUrl) }) { Text(download) }
        },
        dismissButton = {
            TextButton(onClick = { update = null }) { Text(later) }
        }
    )
}
