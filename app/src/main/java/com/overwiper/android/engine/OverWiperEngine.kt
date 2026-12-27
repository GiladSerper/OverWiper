package com.overwiper.android.engine

import android.content.Context
import android.os.StatFs
import android.util.Log
import com.overwiper.android.model.OverwriteState
import com.overwiper.android.model.StorageStats
import com.overwiper.android.model.StorageTarget
import com.overwiper.android.model.WipeStandard
import com.overwiper.android.util.StorageDiscoveryHelper
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Arrays
import java.util.Locale

data class DiskSpaceSnapshot(
    val totalBytes: Long,
    val availableBytes: Long
)

class OverWiperEngine(
    private val context: Context,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val diskSpaceReader: (File) -> DiskSpaceSnapshot = { dir ->
        val stat = StatFs(dir.absolutePath)
        DiskSpaceSnapshot(
            totalBytes = stat.blockCountLong * stat.blockSizeLong,
            availableBytes = stat.availableBlocksLong * stat.blockSizeLong
        )
    },
    private val targetsProvider: (Context) -> List<StorageTarget> = {
        StorageDiscoveryHelper.getAvailableStorageTargets(it)
    }
) {

    private val _state = MutableStateFlow<OverwriteState>(OverwriteState.Idle)
    val state: StateFlow<OverwriteState> = _state.asStateFlow()

    private val _storageStats = MutableStateFlow(StorageStats())
    val storageStats: StateFlow<StorageStats> = _storageStats.asStateFlow()

    private val _availableTargets = MutableStateFlow<List<StorageTarget>>(emptyList())
    val availableTargets: StateFlow<List<StorageTarget>> = _availableTargets.asStateFlow()

    private val _selectedTarget = MutableStateFlow<StorageTarget?>(null)
    val selectedTarget: StateFlow<StorageTarget?> = _selectedTarget.asStateFlow()

    private val _selectedStandard = MutableStateFlow(WipeStandard.NIST_800_88)
    val selectedStandard: StateFlow<WipeStandard> = _selectedStandard.asStateFlow()

    private val _safetyBufferMb = MutableStateFlow(50)
    val safetyBufferMb: StateFlow<Int> = _safetyBufferMb.asStateFlow()

    private var executionJob: Job? = null
    private val scope = CoroutineScope(SupervisorJob() + ioDispatcher)

    init {
        refreshStorageTargets()
    }

    fun setSafetyBufferMb(mb: Int) {
        _safetyBufferMb.value = mb.coerceIn(0, 1000)
    }

    fun setWipeStandard(standard: WipeStandard) {
        _selectedStandard.value = standard
    }

    fun selectStorageTarget(target: StorageTarget) {
        _selectedTarget.value = target
        refreshStorageStats()
    }

    fun refreshStorageTargets(): List<StorageTarget> {
        val targets = targetsProvider(context)
        _availableTargets.value = targets
        if (_selectedTarget.value == null || targets.none { it.id == _selectedTarget.value?.id }) {
            _selectedTarget.value = targets.firstOrNull()
        }
        refreshStorageStats()
        return targets
    }

    // Vault directory located inside the app's sandboxed directory on the selected storage target
    val vaultDir: File
        get() {
            val target = _selectedTarget.value
            val baseDir = target?.directory ?: context.filesDir
            return File(baseDir, "overwiper_vault").apply {
                if (!exists()) {
                    mkdirs()
                }
            }
        }

    fun refreshStorageStats(): StorageStats {
        return try {
            val target = _selectedTarget.value
            val dir = target?.directory ?: context.filesDir
            val snapshot = diskSpaceReader(dir)

            val totalBytes = snapshot.totalBytes.coerceAtLeast(0L)
            val availableBytes = snapshot.availableBytes.coerceAtLeast(0L)
            val usedBytes = (totalBytes - availableBytes).coerceAtLeast(0L)

            val dummyFiles = vaultDir.listFiles() ?: emptyArray()
            var overWiperBytes = 0L
            var fileCount = 0
            for (f in dummyFiles) {
                if (f.isFile) {
                    overWiperBytes += f.length()
                    fileCount++
                }
            }

            val stats = StorageStats(
                totalBytes = totalBytes,
                availableBytes = availableBytes,
                usedBytes = usedBytes,
                overWiperBytes = overWiperBytes,
                overWiperFileCount = fileCount
            )
            _storageStats.value = stats
            stats
        } catch (e: Exception) {
            Log.e(TAG, "Failed to refresh storage stats", e)
            _storageStats.value
        }
    }

    suspend fun purgeResidualFiles(): Boolean = withContext(ioDispatcher) {
        if (_state.value is OverwriteState.Running || _state.value is OverwriteState.Preparing) {
            return@withContext false
        }
        try {
            val files = vaultDir.listFiles() ?: emptyArray()
            var allDeleted = true
            for (file in files) {
                if (file.isFile && !file.delete()) {
                    Log.w(TAG, "Failed to delete vault file: ${file.name}")
                    allDeleted = false
                }
            }
            refreshStorageStats()
            allDeleted
        } catch (e: Exception) {
            Log.e(TAG, "Error purging files", e)
            false
        }
    }

    internal fun calculateChunkSize(remainingBytes: Long): Pair<Long, String> {
        val mb500 = 500L * 1024L * 1024L
        val mb50 = 50L * 1024L * 1024L
        val mb5 = 5L * 1024L * 1024L

        return when {
            remainingBytes > mb500 -> Pair(
                64L * 1024L * 1024L,
                "Phase 1: High-Throughput Saturation (64MB blocks)"
            )
            remainingBytes > mb50 -> Pair(
                10L * 1024L * 1024L,
                "Phase 2: Fine-Tuning Block Saturation (10MB blocks)"
            )
            remainingBytes > mb5 -> Pair(
                1L * 1024L * 1024L,
                "Phase 3: Deep Sector Saturation (1MB blocks)"
            )
            else -> Pair(
                128L * 1024L,
                "Phase 4: Maximum Squeeze (128KB micro-blocks)"
            )
        }
    }

    fun startOverwrite(onComplete: () -> Unit = {}) {
        if (_state.value is OverwriteState.Running || _state.value is OverwriteState.Preparing) return

        executionJob?.cancel()
        _state.value = OverwriteState.Preparing

        executionJob = scope.launch {
            val standard = _selectedStandard.value
            val target = _selectedTarget.value
            val targetName = target?.name ?: "Internal Flash"
            val initialStats = refreshStorageStats()
            val initialFreeSpace = initialStats.availableBytes
            val safetyBufferBytes = _safetyBufferMb.value * 1024L * 1024L
            val targetSaturableBytes = (initialFreeSpace - safetyBufferBytes).coerceAtLeast(0L)
            val startTime = System.currentTimeMillis()

            var totalSessionBytesWritten = 0L
            var filesCreatedThisPass = 0
            var blockCounter = initialStats.overWiperFileCount + 1
            var lastSpeedCheckTime = startTime
            var bytesWrittenSinceLastCheck = 0L
            var currentSpeed = 0.0
            var smoothedSpeed = 0.0

            val bufferSize = 64 * 1024 // 64 KB buffer
            val writeBuffer = ByteArray(bufferSize)
            val secureRandom = SecureRandom()
            val writtenBlockHashes = LinkedHashMap<String, ByteArray>()

            val totalPasses = standard.passes

            try {
                for (pass in 1..totalPasses) {
                    // For multi-pass (DoD), purge files between passes so each pass saturates free space
                    if (pass > 1) {
                        purgeVaultInternal()
                        writtenBlockHashes.clear()
                        filesCreatedThisPass = 0
                        blockCounter = 1
                    }

                    // Prepare buffer according to standard and pass
                    when (standard) {
                        WipeStandard.ZERO_FILL -> Arrays.fill(writeBuffer, 0.toByte())
                        WipeStandard.DOD_5220_22_M -> {
                            when (pass) {
                                1 -> Arrays.fill(writeBuffer, 0x00.toByte())
                                2 -> Arrays.fill(writeBuffer, 0xFF.toByte())
                                else -> secureRandom.nextBytes(writeBuffer)
                            }
                        }
                        WipeStandard.NIST_800_88 -> secureRandom.nextBytes(writeBuffer)
                    }

                    var passFinished = false
                    while (currentCoroutineContext().isActive && !passFinished) {
                        val currentStats = refreshStorageStats()
                        val remainingFree = currentStats.availableBytes

                        if (remainingFree <= maxOf(1024L, safetyBufferBytes)) {
                            passFinished = true
                            break
                        }

                        val effectiveRemaining = (remainingFree - safetyBufferBytes).coerceAtLeast(1024L)
                        val (rawChunkSize, phaseDesc) = calculateChunkSize(effectiveRemaining)
                        val chunkSize = minOf(rawChunkSize, effectiveRemaining)
                        val fileName = String.format(Locale.US, "block_p%d_%06d.dat", pass, blockCounter)
                        val blockFile = File(vaultDir, fileName)
                        var bytesWrittenInThisFile = 0L
                        val blockDigest = if (standard == WipeStandard.NIST_800_88) {
                            MessageDigest.getInstance("SHA-256")
                        } else {
                            null
                        }

                        try {
                            FileOutputStream(blockFile).use { fos ->
                                while (bytesWrittenInThisFile < chunkSize && currentCoroutineContext().isActive) {
                                    val bytesToWrite = minOf(
                                        bufferSize.toLong(),
                                        chunkSize - bytesWrittenInThisFile
                                    ).toInt()

                                    // For NIST 800-88: refresh buffer entropy periodically
                                    if (standard == WipeStandard.NIST_800_88 && (bytesWrittenInThisFile % (512 * 1024) == 0L)) {
                                        secureRandom.nextBytes(writeBuffer)
                                    }

                                    fos.write(writeBuffer, 0, bytesToWrite)
                                    blockDigest?.update(writeBuffer, 0, bytesToWrite)
                                    bytesWrittenInThisFile += bytesToWrite
                                    totalSessionBytesWritten += bytesToWrite
                                    bytesWrittenSinceLastCheck += bytesToWrite

                                    val now = System.currentTimeMillis()
                                    val timeDelta = now - lastSpeedCheckTime
                                    if (timeDelta >= 400) {
                                        val instantSpeed = (bytesWrittenSinceLastCheck.toDouble() / (timeDelta / 1000.0))
                                        smoothedSpeed = if (smoothedSpeed == 0.0) instantSpeed else (smoothedSpeed * 0.7 + instantSpeed * 0.3)
                                        currentSpeed = smoothedSpeed
                                        bytesWrittenSinceLastCheck = 0L
                                        lastSpeedCheckTime = now

                                        val curStats = refreshStorageStats()
                                        val saturatedBytes = (initialFreeSpace - curStats.availableBytes).coerceAtLeast(0L)
                                        val percent = if (targetSaturableBytes > 0) {
                                            (saturatedBytes.toFloat() / targetSaturableBytes.toFloat()).coerceIn(0f, 1f)
                                        } else 1f

                                        val remainingInPass = (curStats.availableBytes - safetyBufferBytes).coerceAtLeast(0L)
                                        val remainingFuturePasses = (totalPasses - pass).coerceAtLeast(0) * targetSaturableBytes
                                        val totalRemainingBytes = remainingInPass + remainingFuturePasses
                                        val etaMillis = if (currentSpeed > 1024 && totalRemainingBytes > 0) {
                                            ((totalRemainingBytes.toDouble() / currentSpeed) * 1000.0).toLong()
                                        } else -1L

                                        _state.value = OverwriteState.Running(
                                            bytesWrittenSession = totalSessionBytesWritten,
                                            totalOverWiperBytes = curStats.overWiperBytes,
                                            currentChunkSizeBytes = chunkSize,
                                            currentSpeedBytesPerSec = currentSpeed,
                                            filesWrittenCount = filesCreatedThisPass + 1,
                                            currentFileName = blockFile.name,
                                            elapsedMillis = now - startTime,
                                            estimatedRemainingMillis = etaMillis,
                                            currentFreeSpaceBytes = curStats.availableBytes,
                                            initialFreeSpaceBytes = initialFreeSpace,
                                            saturationPercent = percent,
                                            phaseDescription = if (totalPasses > 1) "Pass $pass of $totalPasses • $phaseDesc" else phaseDesc,
                                            standard = standard,
                                            currentPass = pass,
                                            totalPasses = totalPasses
                                        )
                                    }
                                }
                                try {
                                    fos.flush()
                                    fos.fd.sync()
                                } catch (syncError: Exception) {
                                    Log.w(TAG, "fsync warning for ${blockFile.name}: ${syncError.message}")
                                }
                            }
                            if (blockDigest != null && bytesWrittenInThisFile > 0) {
                                writtenBlockHashes[blockFile.name] = blockDigest.digest()
                            }
                            filesCreatedThisPass++
                            blockCounter++
                        } catch (e: IOException) {
                            if (blockDigest != null && bytesWrittenInThisFile > 0 && blockFile.exists() && blockFile.length() == bytesWrittenInThisFile) {
                                writtenBlockHashes[blockFile.name] = blockDigest.digest()
                            }
                            if (isDiskFullException(e) || refreshStorageStats().availableBytes <= maxOf(128 * 1024L, safetyBufferBytes)) {
                                Log.i(TAG, "Pass $pass reached storage threshold.")
                                passFinished = true
                            } else {
                                throw e
                            }
                        }
                    }
                }

                // Perform NIST SP 800-88 SHA-256 read-back sampling verification
                val (verificationSuccess, sampledBlocksCount) = runPostWriteVerification(
                    standard = standard,
                    totalSessionBytesWritten = totalSessionBytesWritten,
                    filesCount = filesCreatedThisPass,
                    writtenBlockHashes = writtenBlockHashes
                )

                val finalStats = refreshStorageStats()
                triggerSuccess(
                    totalBytesWritten = totalSessionBytesWritten,
                    filesCount = filesCreatedThisPass,
                    startTime = startTime,
                    finalFreeBytes = finalStats.availableBytes,
                    standard = standard,
                    isNistVerified = verificationSuccess,
                    verifiedBlocksSampled = sampledBlocksCount,
                    targetName = targetName,
                    message = buildCompletionMessage(
                        standard = standard,
                        verificationSuccess = verificationSuccess,
                        sampledBlocksCount = sampledBlocksCount,
                        safetyBufferBytes = safetyBufferBytes
                    )
                )
                onComplete()

            } catch (e: CancellationException) {
                val finalStats = refreshStorageStats()
                _state.value = OverwriteState.Aborted(
                    bytesWrittenSession = totalSessionBytesWritten,
                    filesWrittenCount = filesCreatedThisPass,
                    totalOverWiperBytes = finalStats.overWiperBytes
                )
                throw e
            } catch (e: IOException) {
                if (isDiskFullException(e) || refreshStorageStats().availableBytes <= maxOf(128 * 1024L, safetyBufferBytes)) {
                    val (verificationSuccess, sampledBlocksCount) = runPostWriteVerification(
                        standard = standard,
                        totalSessionBytesWritten = totalSessionBytesWritten,
                        filesCount = filesCreatedThisPass,
                        writtenBlockHashes = writtenBlockHashes
                    )
                    val finalStats = refreshStorageStats()
                    triggerSuccess(
                        totalBytesWritten = totalSessionBytesWritten,
                        filesCount = filesCreatedThisPass,
                        startTime = startTime,
                        finalFreeBytes = finalStats.availableBytes,
                        standard = standard,
                        isNistVerified = verificationSuccess,
                        verifiedBlocksSampled = sampledBlocksCount,
                        targetName = targetName,
                        message = buildCompletionMessage(
                            standard = standard,
                            verificationSuccess = verificationSuccess,
                            sampledBlocksCount = sampledBlocksCount,
                            safetyBufferBytes = safetyBufferBytes
                        )
                    )
                    onComplete()
                } else {
                    Log.e(TAG, "I/O error during overwrite", e)
                    _state.value = OverwriteState.Error(e.message ?: "I/O error during write operation")
                }
            } catch (e: Exception) {
                Log.e(TAG, "Unexpected error during overwrite", e)
                _state.value = OverwriteState.Error(e.message ?: "Unexpected error during write")
            }
        }
    }

    private suspend fun runPostWriteVerification(
        standard: WipeStandard,
        totalSessionBytesWritten: Long,
        filesCount: Int,
        writtenBlockHashes: Map<String, ByteArray>
    ): Pair<Boolean, Int> {
        if (standard != WipeStandard.NIST_800_88 || !currentCoroutineContext().isActive) {
            return Pair(false, 0)
        }
        _state.value = OverwriteState.Running(
            bytesWrittenSession = totalSessionBytesWritten,
            totalOverWiperBytes = refreshStorageStats().overWiperBytes,
            filesWrittenCount = filesCount,
            saturationPercent = 1f,
            phaseDescription = "NIST SP 800-88 Verification: Auditing SHA-256 read-back hashes...",
            standard = standard,
            isVerifying = true,
            verificationProgress = 0.5f
        )
        return performNistVerification(vaultDir, writtenBlockHashes)
    }

    private fun buildCompletionMessage(
        standard: WipeStandard,
        verificationSuccess: Boolean,
        sampledBlocksCount: Int,
        safetyBufferBytes: Long
    ): String {
        return when {
            standard == WipeStandard.NIST_800_88 && verificationSuccess ->
                "NIST SP 800-88 Rev. 1 overwrite verified ($sampledBlocksCount sample blocks matched SHA-256 read-back)."
            standard == WipeStandard.NIST_800_88 && !verificationSuccess ->
                "Overwrite completed, but read-back hash sampling could not verify any written blocks."
            safetyBufferBytes > 0 ->
                "Target reached: Unallocated space saturated with ${_safetyBufferMb.value} MB safety buffer preserved."
            else ->
                "Storage threshold reached (ENOSPC): Unallocated space saturated (${standard.title})."
        }
    }

    private fun purgeVaultInternal() {
        val files = vaultDir.listFiles() ?: return
        for (file in files) {
            if (file.isFile && !file.delete()) {
                Log.w(TAG, "Failed to purge intermediate pass file: ${file.name}")
            }
        }
    }

    /**
     * NIST SP 800-88 Read-Back Sampling Verification.
     * Re-reads up to 10 randomly sampled written blocks from storage, computes their SHA-256
     * digests, and confirms each matches the hash computed while writing and contains non-zero data.
     */
    internal fun performNistVerification(
        dir: File,
        expectedHashes: Map<String, ByteArray>
    ): Pair<Boolean, Int> {
        return try {
            val candidates = dir.listFiles()
                ?.filter { it.isFile && it.length() > 0 && expectedHashes.containsKey(it.name) }
                ?: return Pair(false, 0)

            if (candidates.isEmpty()) return Pair(false, 0)

            val sampleFiles = candidates.shuffled().take(minOf(10, candidates.size))
            val readBuffer = ByteArray(64 * 1024)
            var verifiedCount = 0

            for (file in sampleFiles) {
                val expectedDigest = expectedHashes[file.name] ?: return Pair(false, verifiedCount)
                val actualDigest = MessageDigest.getInstance("SHA-256")
                var hasNonZeroByte = false

                FileInputStream(file).use { fis ->
                    while (true) {
                        val bytesRead = fis.read(readBuffer)
                        if (bytesRead <= 0) break
                        actualDigest.update(readBuffer, 0, bytesRead)
                        if (!hasNonZeroByte) {
                            for (i in 0 until bytesRead) {
                                if (readBuffer[i] != 0.toByte()) {
                                    hasNonZeroByte = true
                                    break
                                }
                            }
                        }
                    }
                }

                if (!hasNonZeroByte || !MessageDigest.isEqual(expectedDigest, actualDigest.digest())) {
                    return Pair(false, verifiedCount)
                }
                verifiedCount++
            }
            Pair(verifiedCount > 0, verifiedCount)
        } catch (e: Exception) {
            Log.e(TAG, "NIST verification check failed", e)
            Pair(false, 0)
        }
    }

    private fun triggerSuccess(
        totalBytesWritten: Long,
        filesCount: Int,
        startTime: Long,
        finalFreeBytes: Long,
        standard: WipeStandard,
        isNistVerified: Boolean,
        verifiedBlocksSampled: Int,
        targetName: String,
        message: String
    ) {
        val duration = (System.currentTimeMillis() - startTime).coerceAtLeast(1L)
        val avgSpeed = (totalBytesWritten.toDouble() / (duration / 1000.0))

        _state.value = OverwriteState.Completed(
            totalBytesWritten = totalBytesWritten,
            filesCount = filesCount,
            durationMillis = duration,
            avgSpeedBytesPerSec = avgSpeed,
            finalFreeSpaceBytes = finalFreeBytes,
            standard = standard,
            isNistVerified = isNistVerified,
            verifiedBlocksSampled = verifiedBlocksSampled,
            targetName = targetName,
            successMessage = message,
            completedAtMillis = System.currentTimeMillis()
        )
    }

    internal fun isDiskFullException(e: IOException): Boolean {
        val msg = (e.message ?: "").lowercase(Locale.US)
        return msg.contains("enospc") ||
                msg.contains("no space left") ||
                msg.contains("disk full") ||
                msg.contains("out of space") ||
                msg.contains("space limit")
    }

    fun abort() {
        executionJob?.cancel()
        executionJob = null
        scope.launch { refreshStorageStats() }
    }

    suspend fun abortAndWait() {
        val job = executionJob
        executionJob = null
        job?.cancelAndJoin()
        withContext(ioDispatcher) {
            refreshStorageStats()
        }
    }

    fun resetToIdle() {
        executionJob?.cancel()
        executionJob = null
        _state.value = OverwriteState.Idle
        scope.launch { refreshStorageStats() }
    }

    fun shutdown() {
        executionJob?.cancel()
        executionJob = null
        scope.cancel()
    }

    companion object {
        private const val TAG = "OverWiperEngine"
    }
}
