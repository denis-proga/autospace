@file:OptIn(kotlin.js.ExperimentalWasmJsInterop::class)

package com.autospace.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberUpdatedState
import kotlin.io.encoding.Base64
import kotlin.js.JsString

@JsFun(
    """(limit, selected, tooLarge, unreadable) => {
        const input = document.createElement('input');
        input.type = 'file';
        input.accept = 'image/jpeg,image/png';
        input.onchange = () => {
            const file = input.files[0];
            if (!file) return;
            if (file.size > limit) { tooLarge(); return; }
            const reader = new FileReader();
            reader.onload = () => selected(reader.result.split(',')[1] || '');
            reader.onerror = unreadable;
            reader.readAsDataURL(file);
        };
        input.click();
    }"""
)
private external fun selectPhoto(limit: Int, selected: (JsString) -> Unit, tooLarge: () -> Unit, unreadable: () -> Unit)

@Composable
internal actual fun rememberAvatarPicker(onResult: (AvatarPickResult) -> Unit): () -> Unit {
    val callback = rememberUpdatedState(onResult)
    return {
        selectPhoto(
            MAX_PROFILE_PHOTO_BYTES,
            { encoded ->
                val bytes = runCatching { Base64.decode(encoded.toString()) }.getOrNull()
                callback.value(if (bytes == null || bytes.isEmpty()) AvatarPickResult.Unreadable else AvatarPickResult.Picked(bytes))
            },
            { callback.value(AvatarPickResult.TooLarge) },
            { callback.value(AvatarPickResult.Unreadable) }
        )
    }
}
