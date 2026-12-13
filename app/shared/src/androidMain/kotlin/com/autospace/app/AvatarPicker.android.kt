package com.autospace.app

import android.content.ContentResolver
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.IOException

@Composable
internal actual fun rememberAvatarPicker(onResult: (AvatarPickResult) -> Unit): () -> Unit {
    val resolver = LocalContext.current.contentResolver
    val callback = rememberUpdatedState(onResult)
    val scope = rememberCoroutineScope()
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null && uri.scheme == ContentResolver.SCHEME_CONTENT) {
            scope.launch {
                val result = withContext(Dispatchers.IO) {
                    try {
                        resolver.openInputStream(uri)?.use { input ->
                            val output = ByteArrayOutputStream()
                            val buffer = ByteArray(8192)
                            while (true) {
                                val count = input.read(buffer)
                                if (count < 0) break
                                if (output.size() + count > MAX_PROFILE_PHOTO_BYTES) {
                                    return@withContext AvatarPickResult.TooLarge
                                }
                                output.write(buffer, 0, count)
                            }
                            AvatarPickResult.Picked(output.toByteArray())
                        } ?: AvatarPickResult.Unreadable
                    } catch (_: IOException) {
                        AvatarPickResult.Unreadable
                    } catch (_: SecurityException) {
                        AvatarPickResult.Unreadable
                    }
                }
                callback.value(result)
            }
        } else if (uri != null) {
            callback.value(AvatarPickResult.Unreadable)
        }
    }
    return { launcher.launch("image/*") }
}
