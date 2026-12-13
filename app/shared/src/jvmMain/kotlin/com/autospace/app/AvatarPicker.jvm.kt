package com.autospace.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.awt.FileDialog
import java.awt.Frame
import java.io.File
import java.io.IOException

@Composable
internal actual fun rememberAvatarPicker(onResult: (AvatarPickResult) -> Unit): () -> Unit {
    val callback = rememberUpdatedState(onResult)
    val scope = rememberCoroutineScope()
    return {
        val picker = FileDialog(null as Frame?, "AutoSpace", FileDialog.LOAD)
        picker.isVisible = true
        val path = picker.files.singleOrNull()
        picker.dispose()
        if (path != null) {
            scope.launch {
                val result = withContext(Dispatchers.IO) { readProfilePhoto(path) }
                callback.value(result)
            }
        }
    }
}

private fun readProfilePhoto(path: File): AvatarPickResult = try {
    if (!path.isFile) {
        AvatarPickResult.Unreadable
    } else {
        val bytes = path.inputStream().use { it.readNBytes(MAX_PROFILE_PHOTO_BYTES + 1) }
        if (bytes.size > MAX_PROFILE_PHOTO_BYTES) AvatarPickResult.TooLarge else AvatarPickResult.Picked(bytes)
    }
} catch (_: IOException) {
    AvatarPickResult.Unreadable
}
