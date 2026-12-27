package com.overwiper.android

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.overwiper.android.engine.DiskSpaceSnapshot
import com.overwiper.android.engine.OverWiperEngine
import com.overwiper.android.model.OverwriteState
import com.overwiper.android.model.StorageTarget
import com.overwiper.android.model.StorageType
import com.overwiper.android.model.WipeStandard
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.security.MessageDigest

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class OverWiperEngineTest {

    private lateinit var tempRoot: File
    private lateinit var engine: OverWiperEngine
    private val context: Context = ApplicationProvider.getApplicationContext()

    @Before
    fun setUp() {
        tempRoot = Files.createTempDirectory("overwiper_engine_test").toFile()
    }

    @After
    fun tearDown() {
        if (::engine.isInitialized) {
            engine.shutdown()
        }
        tempRoot.deleteRecursively()
    }

    private fun createEngine(totalBytes: Long, initialFreeBytes: Long): OverWiperEngine {
        val target = StorageTarget(
            id = "test_flash",
            name = "Test Flash",
            type = StorageType.INTERNAL_FLASH,
            directory = tempRoot,
            totalBytes = totalBytes,
            availableBytes = initialFreeBytes,
            isRemovable = false
        )

        return OverWiperEngine(
            context = context,
            ioDispatcher = Dispatchers.IO,
            diskSpaceReader = { dir ->
                val vault = File(dir, "overwiper_vault")
                val writtenBytes = vault.listFiles()?.filter { it.isFile }?.sumOf { it.length() } ?: 0L
                val remaining = (initialFreeBytes - writtenBytes).coerceAtLeast(0L)
                DiskSpaceSnapshot(totalBytes = totalBytes, availableBytes = remaining)
            },
            targetsProvider = { listOf(target) }
        )
    }

    @Test
    fun `safety buffer clamps to valid range`() {
        engine = createEngine(totalBytes = 100L * 1024 * 1024, initialFreeBytes = 50L * 1024 * 1024)
        engine.setSafetyBufferMb(-10)
        assertEquals(0, engine.safetyBufferMb.value)

        engine.setSafetyBufferMb(2500)
        assertEquals(1000, engine.safetyBufferMb.value)

        engine.setSafetyBufferMb(50)
        assertEquals(50, engine.safetyBufferMb.value)
    }

    @Test
    fun `calculateChunkSize steps down across all four phases`() {
        engine = createEngine(totalBytes = 10L * 1024 * 1024, initialFreeBytes = 5L * 1024 * 1024)

        val (phase1Size, _) = engine.calculateChunkSize(600L * 1024 * 1024)
        assertEquals(64L * 1024 * 1024, phase1Size)

        val (phase2Size, _) = engine.calculateChunkSize(100L * 1024 * 1024)
        assertEquals(10L * 1024 * 1024, phase2Size)

        val (phase3Size, _) = engine.calculateChunkSize(10L * 1024 * 1024)
        assertEquals(1L * 1024 * 1024, phase3Size)

        val (phase4Size, _) = engine.calculateChunkSize(2L * 1024 * 1024)
        assertEquals(128L * 1024L, phase4Size)
    }

    @Test
    fun `isDiskFullException identifies disk full messages accurately`() {
        engine = createEngine(totalBytes = 10L * 1024 * 1024, initialFreeBytes = 5L * 1024 * 1024)

        assertTrue(engine.isDiskFullException(IOException("write failed: ENOSPC (No space left on device)")))
        assertTrue(engine.isDiskFullException(IOException("Disk full")))
        assertTrue(engine.isDiskFullException(IOException("Out of space")))
        assertFalse(engine.isDiskFullException(IOException("Permission denied")))
    }

    @Test
    fun `nist overwrite saturates to safety buffer, passes SHA-256 read-back verification, and purges cleanly`() = runBlocking {
        // 4 MB total, 2.5 MB free, 2 MB safety buffer -> should write ~512 KB (4 blocks of 128 KB)
        val total = 4L * 1024 * 1024
        val free = (2.5 * 1024 * 1024).toLong()
        engine = createEngine(totalBytes = total, initialFreeBytes = free)
        engine.setSafetyBufferMb(2)
        engine.setWipeStandard(WipeStandard.NIST_800_88)

        engine.startOverwrite()

        val completed = withTimeout(15_000L) {
            engine.state.first { it is OverwriteState.Completed || it is OverwriteState.Error }
        }
        assertTrue("Expected Completed state but got $completed", completed is OverwriteState.Completed)
        val result = completed as OverwriteState.Completed
        assertTrue("Expected bytes written > 0", result.totalBytesWritten >= 512L * 1024L)
        assertTrue("Expected NIST SHA-256 read-back verification to succeed", result.isNistVerified)
        assertTrue("Expected at least 1 block sampled", result.verifiedBlocksSampled >= 1)
        assertEquals(2L * 1024 * 1024, result.finalFreeSpaceBytes)

        // Purge vault and verify space reclaimed
        val purged = engine.purgeResidualFiles()
        assertTrue("Purge should succeed", purged)
        assertEquals(0L, engine.storageStats.value.overWiperBytes)
        assertEquals(0, engine.storageStats.value.overWiperFileCount)
    }

    @Test
    fun `nist verification fails when a written block is tampered or zeroed`() {
        engine = createEngine(totalBytes = 4L * 1024 * 1024, initialFreeBytes = 2L * 1024 * 1024)
        val vault = engine.vaultDir
        val sampleFile = File(vault, "block_p1_000001.dat")
        val originalBytes = ByteArray(1024) { (it % 251 + 1).toByte() }
        sampleFile.writeBytes(originalBytes)

        val expectedHash = MessageDigest.getInstance("SHA-256").digest(originalBytes)
        val (validPass, count) = engine.performNistVerification(vault, mapOf(sampleFile.name to expectedHash))
        assertTrue(validPass)
        assertEquals(1, count)

        // Tamper with 1 byte on disk
        originalBytes[0] = (originalBytes[0].toInt() xor 0xFF).toByte()
        sampleFile.writeBytes(originalBytes)
        val (tamperedPass, _) = engine.performNistVerification(vault, mapOf(sampleFile.name to expectedHash))
        assertFalse("Tampered block must fail SHA-256 read-back check", tamperedPass)

        // Zeroed block even with matching zero hash must fail non-zero entropy check
        val zeroBytes = ByteArray(1024) { 0 }
        sampleFile.writeBytes(zeroBytes)
        val zeroHash = MessageDigest.getInstance("SHA-256").digest(zeroBytes)
        val (zeroPass, _) = engine.performNistVerification(vault, mapOf(sampleFile.name to zeroHash))
        assertFalse("All-zero block must fail NIST entropy read-back check", zeroPass)
    }

    @Test
    fun `dod 3-pass overwrite completes all three passes without claiming NIST verification`() = runBlocking {
        val total = 4L * 1024 * 1024
        val free = (2.25 * 1024 * 1024).toLong()
        engine = createEngine(totalBytes = total, initialFreeBytes = free)
        engine.setSafetyBufferMb(2)
        engine.setWipeStandard(WipeStandard.DOD_5220_22_M)

        engine.startOverwrite()

        val completed = withTimeout(15_000L) {
            engine.state.first { it is OverwriteState.Completed || it is OverwriteState.Error }
        }
        assertTrue("Expected Completed state but got $completed", completed is OverwriteState.Completed)
        val result = completed as OverwriteState.Completed
        // 3 passes * 256 KB = 768 KB total written across session
        assertTrue("Expected 3-pass write volume >= 768 KB", result.totalBytesWritten >= 768L * 1024L)
        assertFalse("DoD mode should not claim NIST read-back verification", result.isNistVerified)
        assertEquals(0, result.verifiedBlocksSampled)
    }
}
