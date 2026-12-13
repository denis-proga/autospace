package com.autospace.app

import androidx.compose.runtime.Composable

internal const val MAX_PROFILE_PHOTO_BYTES = 8 * 1024 * 1024
internal val profilePhotoId = Regex("photo_[0-9a-f]{14}")

internal sealed interface AvatarPickResult {
    data class Picked(val bytes: ByteArray) : AvatarPickResult
    data object TooLarge : AvatarPickResult
    data object Unreadable : AvatarPickResult
}

@Composable
internal expect fun rememberAvatarPicker(onResult: (AvatarPickResult) -> Unit): () -> Unit
