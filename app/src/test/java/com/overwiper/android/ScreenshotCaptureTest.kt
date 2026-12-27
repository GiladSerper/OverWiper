package com.overwiper.android

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.github.takahirom.roborazzi.captureRoboImage
import com.overwiper.android.model.OverwriteState
import com.overwiper.android.model.StorageStats
import com.overwiper.android.model.StorageTarget
import com.overwiper.android.model.StorageType
import com.overwiper.android.model.WipeStandard
import com.overwiper.android.ui.components.OverWiperGlyph
import com.overwiper.android.ui.screens.ActiveOperationScreen
import com.overwiper.android.ui.screens.DashboardScreen
import com.overwiper.android.ui.theme.BrandBlue
import com.overwiper.android.ui.theme.BrandBlueLight
import com.overwiper.android.ui.theme.OverWiperTheme
import com.overwiper.android.ui.theme.SlateBackground
import com.overwiper.android.ui.theme.SlateBorder
import com.overwiper.android.ui.theme.SlateSurfaceElevated
import com.overwiper.android.ui.theme.TextMuted
import com.overwiper.android.ui.theme.TextPrimary
import com.overwiper.android.util.BatteryStatus
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = RobolectricDeviceQualifiers.Pixel8, sdk = [34])
class ScreenshotCaptureTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun capture_dashboard_screen() {
        val totalBytes = (9.70 * 1024 * 1024 * 1024).toLong()
        val availableBytes = (7.33 * 1024 * 1024 * 1024).toLong()
        val usedBytes = totalBytes - availableBytes

        val mockStats = StorageStats(
            totalBytes = totalBytes,
            availableBytes = availableBytes,
            usedBytes = usedBytes
        )

        val target = StorageTarget(
            id = "internal",
            name = "Internal Flash Storage",
            type = StorageType.INTERNAL_FLASH,
            directory = File(System.getProperty("java.io.tmpdir"), "overwiper_mock_storage"),
            totalBytes = totalBytes,
            availableBytes = availableBytes,
            isRemovable = false
        )

        composeTestRule.setContent {
            OverWiperTheme {
                DashboardScreen(
                    storageStats = mockStats,
                    batteryStatus = BatteryStatus(levelPercentage = 100, isCharging = true, isPlugged = true),
                    availableTargets = listOf(target),
                    selectedTarget = target,
                    selectedStandard = WipeStandard.NIST_800_88,
                    safetyBufferMb = 50,
                    isPurging = false,
                    showPreFlightChecklist = false,
                    showLowBatteryDialog = false,
                    onSelectTarget = {},
                    onSelectStandard = {},
                    onSelectSafetyBuffer = {},
                    onStartOverwrite = {},
                    onConfirmPreFlightAndStart = {},
                    onDismissPreFlightChecklist = {},
                    onPurgeResidualFiles = {},
                    onRefreshStats = {},
                    onOpenTutorial = {},
                    onDismissLowBatteryDialog = {},
                    onProceedWithLowBattery = {}
                )
            }
        }

        composeTestRule.onRoot().captureRoboImage(filePath = "src/test/screenshots/main-screen.png")
    }

    @Test
    fun capture_active_screen() {
        val runningState = OverwriteState.Running(
            bytesWrittenSession = 2L * 1024 * 1024 * 1024,
            totalOverWiperBytes = 2L * 1024 * 1024 * 1024,
            currentChunkSizeBytes = 64L * 1024 * 1024,
            currentSpeedBytesPerSec = 663.0 * 1024 * 1024,
            filesWrittenCount = 34,
            currentFileName = "block_p1_000034.dat",
            elapsedMillis = 3_000L,
            estimatedRemainingMillis = 8_000L,
            currentFreeSpaceBytes = (5.27 * 1024 * 1024 * 1024).toLong(),
            initialFreeSpaceBytes = (7.33 * 1024 * 1024 * 1024).toLong(),
            saturationPercent = 0.16f,
            phaseDescription = "Phase 1: High-Throughput Saturation (64MB blocks)",
            standard = WipeStandard.NIST_800_88,
            currentPass = 1,
            totalPasses = 1,
            isVerifying = false
        )

        composeTestRule.setContent {
            OverWiperTheme {
                ActiveOperationScreen(
                    state = runningState,
                    systemPercent = 0.25f,
                    showAbortDialog = false,
                    onRequestAbort = {},
                    onDismissAbortDialog = {},
                    onConfirmAbort = {}
                )
            }
        }

        composeTestRule.onRoot().captureRoboImage(filePath = "src/test/screenshots/erase-screen.png")
    }

    @Test
    fun capture_logo() {
        composeTestRule.setContent {
            OverWiperTheme {
                Box(
                    modifier = Modifier
                        .size(128.dp)
                        .clip(RoundedCornerShape(28.dp))
                        .background(SlateSurfaceElevated)
                        .border(1.5.dp, SlateBorder, RoundedCornerShape(28.dp))
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    OverWiperGlyph(size = 96.dp)
                }
            }
        }

        composeTestRule.onRoot().captureRoboImage(filePath = "src/test/screenshots/logo.png")
    }

    @Test
    fun capture_banner() {
        composeTestRule.setContent {
            OverWiperTheme {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(110.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(SlateSurfaceElevated)
                        .border(1.dp, SlateBorder, RoundedCornerShape(16.dp))
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(SlateBackground)
                                .border(1.dp, SlateBorder, RoundedCornerShape(16.dp))
                                .padding(8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            OverWiperGlyph(size = 48.dp)
                        }
                        Spacer(modifier = Modifier.width(16.dp))
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "OverWiper",
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        fontWeight = FontWeight.Black,
                                        fontSize = 24.sp,
                                        letterSpacing = (-0.5).sp
                                    ),
                                    color = TextPrimary
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(BrandBlue.copy(alpha = 0.2f))
                                        .border(1.dp, BrandBlue.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
                                        .padding(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = "NIST SP 800-88",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp
                                        ),
                                        color = BrandBlueLight
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Secure Flash Storage Sanitizer for Android",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp
                                ),
                                color = BrandBlueLight
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Offline unallocated flash saturation • Trade-in privacy helper",
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                color = TextMuted
                            )
                        }
                    }
                }
            }
        }

        composeTestRule.onRoot().captureRoboImage(filePath = "src/test/screenshots/banner.png")
    }
}
