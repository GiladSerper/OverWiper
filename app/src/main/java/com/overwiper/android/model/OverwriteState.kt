package com.overwiper.android.model

sealed interface OverwriteState {
    object Idle : OverwriteState

    object Preparing : OverwriteState

    data class Running(
        val bytesWrittenSession: Long = 0L,
        val totalOverWiperBytes: Long = 0L,
        val currentChunkSizeBytes: Long = 64L * 1024 * 1024,
        val currentSpeedBytesPerSec: Double = 0.0,
        val filesWrittenCount: Int = 0,
        val currentFileName: String = "",
        val elapsedMillis: Long = 0L,
        val estimatedRemainingMillis: Long = -1L,
        val currentFreeSpaceBytes: Long = 0L,
        val initialFreeSpaceBytes: Long = 0L,
        val saturationPercent: Float = 0f,
        val phaseDescription: String = "Phase 1: High-Throughput Saturation (64MB blocks)",
        val standard: WipeStandard = WipeStandard.NIST_800_88,
        val currentPass: Int = 1,
        val totalPasses: Int = 1,
        val isVerifying: Boolean = false,
        val verificationProgress: Float = 0f
    ) : OverwriteState

    data class Aborted(
        val bytesWrittenSession: Long,
        val filesWrittenCount: Int,
        val totalOverWiperBytes: Long
    ) : OverwriteState

    data class Completed(
        val totalBytesWritten: Long,
        val filesCount: Int,
        val durationMillis: Long,
        val avgSpeedBytesPerSec: Double,
        val finalFreeSpaceBytes: Long,
        val standard: WipeStandard = WipeStandard.NIST_800_88,
        val isNistVerified: Boolean = false,
        val verifiedBlocksSampled: Int = 0,
        val targetName: String = "Internal Flash",
        val successMessage: String = "Unallocated flash storage saturation complete.",
        val completedAtMillis: Long = System.currentTimeMillis()
    ) : OverwriteState

    data class Error(
        val message: String
    ) : OverwriteState
}
