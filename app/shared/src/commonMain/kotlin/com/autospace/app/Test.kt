package com.autospace.app

import kotlinx.serialization.Serializable

enum class TestMode {
    LEARNING,
    EXAM
}

@Serializable
data class TestInfo(
    val number: Int,
    val title: String? = null
)
