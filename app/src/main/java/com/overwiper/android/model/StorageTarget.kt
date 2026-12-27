package com.overwiper.android.model

import java.io.File

data class StorageTarget(
    val id: String,
    val name: String,
    val type: StorageType,
    val directory: File,
    val totalBytes: Long,
    val availableBytes: Long,
    val isRemovable: Boolean = false
)

enum class StorageType {
    INTERNAL_FLASH,
    EXTERNAL_SD_CARD
}
