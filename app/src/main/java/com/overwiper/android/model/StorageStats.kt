package com.overwiper.android.model

import java.util.Locale

data class StorageStats(
    val totalBytes: Long = 0L,
    val availableBytes: Long = 0L,
    val usedBytes: Long = 0L,
    val overWiperBytes: Long = 0L,
    val overWiperFileCount: Int = 0
) {
    val usedPercentage: Float
        get() = if (totalBytes > 0) (usedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else 0f

    val overWiperPercentage: Float
        get() = if (totalBytes > 0) (overWiperBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else 0f

    val freePercentage: Float
        get() = if (totalBytes > 0) (availableBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else 0f

    val systemRatio: Float
        get() = if (totalBytes > 0) {
            ((usedBytes - overWiperBytes).coerceAtLeast(0L).toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
        } else 0f

    companion object {
        fun formatBytes(bytes: Long): String {
            if (bytes <= 0) return "0 B"
            val units = arrayOf("B", "KB", "MB", "GB", "TB")
            var count = bytes.toDouble()
            var unitIndex = 0
            while (count >= 1024 && unitIndex < units.size - 1) {
                count /= 1024
                unitIndex++
            }
            return if (unitIndex == 0) {
                "${count.toLong()} B"
            } else {
                String.format(Locale.US, "%.2f %s", count, units[unitIndex])
            }
        }

        fun formatSpeed(bytesPerSec: Double): String {
            if (bytesPerSec <= 0) return "0 MB/s"
            val mbPerSec = bytesPerSec / (1024.0 * 1024.0)
            return if (mbPerSec >= 1024.0) {
                String.format(Locale.US, "%.2f GB/s", mbPerSec / 1024.0)
            } else {
                String.format(Locale.US, "%.1f MB/s", mbPerSec)
            }
        }

        fun formatDuration(millis: Long): String {
            val safeMillis = millis.coerceAtLeast(0L)
            val seconds = (safeMillis / 1000) % 60
            val minutes = (safeMillis / (1000 * 60)) % 60
            val hours = safeMillis / (1000 * 60 * 60)
            return if (hours > 0) {
                String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
            } else {
                String.format(Locale.US, "%02d:%02d", minutes, seconds)
            }
        }
    }
}
