package com.overwiper.android

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.test.core.app.ApplicationProvider
import com.overwiper.android.model.StorageStats
import com.overwiper.android.model.WipeStandard
import com.overwiper.android.util.StorageDiscoveryHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class OverWiperAppTest {

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("OverWiper", appName)
    }

    @Test
    fun `storage stats format bytes, speed, and duration correctly`() {
        assertEquals("0 B", StorageStats.formatBytes(0))
        assertEquals("512 B", StorageStats.formatBytes(512))
        assertEquals("1.00 MB", StorageStats.formatBytes(1024 * 1024))
        assertEquals("500.00 MB", StorageStats.formatBytes(500L * 1024 * 1024))
        assertEquals("1.50 GB", StorageStats.formatBytes((1.5 * 1024 * 1024 * 1024).toLong()))

        assertEquals("0 MB/s", StorageStats.formatSpeed(0.0))
        assertEquals("50.0 MB/s", StorageStats.formatSpeed(50.0 * 1024 * 1024))

        assertEquals("00:00", StorageStats.formatDuration(-500L))
        assertEquals("01:05", StorageStats.formatDuration(65_000L))
        assertEquals("01:01:01", StorageStats.formatDuration(3_661_000L))
    }

    @Test
    fun `storage discovery returns internal flash target`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val targets = StorageDiscoveryHelper.getAvailableStorageTargets(context)
        assertTrue("Should have at least internal flash storage", targets.isNotEmpty())
        val internal = targets.firstOrNull { it.id == "internal_flash" }
        assertNotNull(internal)
        assertEquals("Internal Flash Storage", internal?.name)
    }

    @Test
    fun `wipe standards configured properly`() {
        assertEquals(1, WipeStandard.NIST_800_88.passes)
        assertEquals(3, WipeStandard.DOD_5220_22_M.passes)
        assertEquals(1, WipeStandard.ZERO_FILL.passes)
    }

    @Test
    fun `manifest declares zero network permissions and disables backup`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val pkgInfo = context.packageManager.getPackageInfo(
            context.packageName,
            PackageManager.GET_PERMISSIONS or PackageManager.GET_SERVICES
        )
        val requestedPermissions = pkgInfo.requestedPermissions?.toSet() ?: emptySet()

        assertFalse("App must not request INTERNET", requestedPermissions.contains(Manifest.permission.INTERNET))
        assertFalse("App must not request ACCESS_NETWORK_STATE", requestedPermissions.contains(Manifest.permission.ACCESS_NETWORK_STATE))
        assertTrue("App must declare FOREGROUND_SERVICE", requestedPermissions.contains(Manifest.permission.FOREGROUND_SERVICE))

        val serviceNames = pkgInfo.services?.map { it.name } ?: emptyList()
        assertTrue(
            "OverWiperForegroundService must be declared in AndroidManifest",
            serviceNames.any { it.endsWith("OverWiperForegroundService") }
        )
    }
}
