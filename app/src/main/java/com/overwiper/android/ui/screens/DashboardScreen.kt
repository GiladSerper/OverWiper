package com.overwiper.android.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.BatteryAlert
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SdCard
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.overwiper.android.model.StorageStats
import com.overwiper.android.model.StorageTarget
import com.overwiper.android.model.StorageType
import com.overwiper.android.model.WipeStandard
import com.overwiper.android.ui.components.BatteryBadge
import com.overwiper.android.ui.components.BrandHeader
import com.overwiper.android.ui.components.PreFlightChecklistModal
import com.overwiper.android.ui.components.SectorGridMap
import com.overwiper.android.ui.components.StorageVisualBar
import com.overwiper.android.ui.theme.BrandBlue
import com.overwiper.android.ui.theme.BrandBlueLight
import com.overwiper.android.ui.theme.SlateBackground
import com.overwiper.android.ui.theme.SlateBorder
import com.overwiper.android.ui.theme.SlateSurface
import com.overwiper.android.ui.theme.SlateSurfaceElevated
import com.overwiper.android.ui.theme.StatusSuccess
import com.overwiper.android.ui.theme.StatusWarning
import com.overwiper.android.ui.theme.TextMuted
import com.overwiper.android.ui.theme.TextPrimary
import com.overwiper.android.ui.theme.TextSecondary
import com.overwiper.android.util.BatteryStatus

@Composable
fun DashboardScreen(
    storageStats: StorageStats,
    batteryStatus: BatteryStatus,
    availableTargets: List<StorageTarget>,
    selectedTarget: StorageTarget?,
    selectedStandard: WipeStandard,
    safetyBufferMb: Int,
    isPurging: Boolean,
    showPreFlightChecklist: Boolean,
    showLowBatteryDialog: Boolean,
    onSelectTarget: (StorageTarget) -> Unit,
    onSelectStandard: (WipeStandard) -> Unit,
    onSelectSafetyBuffer: (Int) -> Unit,
    onStartOverwrite: () -> Unit,
    onConfirmPreFlightAndStart: () -> Unit,
    onDismissPreFlightChecklist: () -> Unit,
    onPurgeResidualFiles: () -> Unit,
    onRefreshStats: () -> Unit,
    onOpenTutorial: () -> Unit,
    onDismissLowBatteryDialog: () -> Unit,
    onProceedWithLowBattery: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()
    var showStandardDialog by remember { mutableStateOf(false) }
    var showSectorMapPreview by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(SlateBackground)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                BrandHeader()

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onOpenTutorial) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.HelpOutline,
                            contentDescription = "Trade-In Guide",
                            tint = TextSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    BatteryBadge(batteryStatus = batteryStatus)
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            if (!batteryStatus.isAdequateForOverwrite) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(StatusWarning.copy(alpha = 0.1f))
                        .border(1.dp, StatusWarning.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                        .padding(14.dp)
                ) {
                    Row(verticalAlignment = Alignment.Top) {
                        Icon(
                            imageVector = Icons.Default.BatteryAlert,
                            contentDescription = null,
                            tint = StatusWarning,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Battery is at ${batteryStatus.levelPercentage}%",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                color = StatusWarning
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Continuous storage overwriting uses noticeable battery. For safety, plug in your charger before starting.",
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                                color = TextSecondary
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }

            if (availableTargets.size > 1) {
                Text(
                    text = "Storage Medium",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        color = TextSecondary
                    )
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    availableTargets.forEach { target ->
                        val isSelected = target.id == selectedTarget?.id
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isSelected) BrandBlue.copy(alpha = 0.15f) else SlateSurfaceElevated)
                                .border(
                                    1.dp,
                                    if (isSelected) BrandBlue else SlateBorder,
                                    RoundedCornerShape(12.dp)
                                )
                                .clickable { onSelectTarget(target) }
                                .padding(12.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = if (target.type == StorageType.EXTERNAL_SD_CARD) Icons.Default.SdCard else Icons.Default.Storage,
                                    contentDescription = null,
                                    tint = if (isSelected) BrandBlueLight else TextMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = target.name,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = if (isSelected) TextPrimary else TextSecondary,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = "${StorageStats.formatBytes(target.availableBytes)} free",
                                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                        color = if (isSelected) BrandBlueLight else TextMuted
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(SlateSurface)
                    .border(1.dp, SlateBorder, RoundedCornerShape(16.dp))
                    .padding(18.dp)
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = selectedTarget?.name ?: "Internal Storage",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp
                            ),
                            color = TextSecondary
                        )

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { showSectorMapPreview = !showSectorMapPreview }) {
                                Icon(
                                    imageVector = Icons.Default.GridOn,
                                    contentDescription = "Toggle Sector Matrix",
                                    tint = if (showSectorMapPreview) BrandBlueLight else TextSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(onClick = onRefreshStats) {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = "Refresh storage info",
                                    tint = TextSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    StorageVisualBar(stats = storageStats)

                    if (showSectorMapPreview) {
                        Spacer(modifier = Modifier.height(16.dp))
                        val systemRatio = if (storageStats.totalBytes > 0) {
                            storageStats.systemRatio
                        } else 0.4f
                        val dummyRatio = if (storageStats.availableBytes + storageStats.overWiperBytes > 0) {
                            (storageStats.overWiperBytes.toFloat() / (storageStats.availableBytes + storageStats.overWiperBytes).toFloat())
                        } else 0f

                        SectorGridMap(
                            systemPercent = systemRatio,
                            saturationPercent = dummyRatio
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(SlateSurfaceElevated)
                    .border(1.dp, SlateBorder, RoundedCornerShape(16.dp))
                    .clickable { onOpenTutorial() }
                    .padding(16.dp)
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(StatusSuccess.copy(alpha = 0.15f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Layers,
                                    contentDescription = null,
                                    tint = StatusSuccess,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Preparing for Trade-In or Resale?",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp
                                ),
                                color = TextPrimary
                            )
                        }

                        Text(
                            text = "View Guide",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp
                            ),
                            color = BrandBlueLight
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = "Follow the 3-step 'Sandwich' protocol to overwrite residual unallocated flash storage before selling or donating your device.",
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, lineHeight = 17.sp),
                        color = TextSecondary
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StepIndicator(
                            step = "1",
                            title = "Reset",
                            active = false,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = TextMuted,
                            modifier = Modifier.size(12.dp)
                        )
                        StepIndicator(
                            step = "2",
                            title = "OverWiper",
                            active = true,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = TextMuted,
                            modifier = Modifier.size(12.dp)
                        )
                        StepIndicator(
                            step = "3",
                            title = "Final Reset",
                            active = false,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(SlateSurfaceElevated)
                    .border(1.dp, SlateBorder, RoundedCornerShape(16.dp))
                    .clickable { showStandardDialog = true }
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Tune,
                                contentDescription = null,
                                tint = BrandBlueLight,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Sanitization Standard",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 12.sp
                                ),
                                color = TextMuted
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = selectedStandard.title,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.sp
                            ),
                            color = TextPrimary
                        )
                        Text(
                            text = selectedStandard.subtitle,
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                            color = TextSecondary
                        )
                    }
                    TextButton(onClick = { showStandardDialog = true }) {
                        Text(
                            text = "Change",
                            color = BrandBlueLight,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(SlateSurfaceElevated)
                    .border(1.dp, SlateBorder, RoundedCornerShape(16.dp))
                    .padding(16.dp)
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Security,
                                contentDescription = null,
                                tint = StatusSuccess,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Safety Margin (Anti-Freeze Buffer)",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp
                                ),
                                color = TextPrimary
                            )
                        }

                        Text(
                            text = if (safetyBufferMb > 0) "$safetyBufferMb MB" else "True Zero",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            ),
                            color = if (safetyBufferMb > 0) StatusSuccess else StatusWarning
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = "Leaving a small buffer prevents Android OS background services from freezing the device at true 0 B capacity.",
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, lineHeight = 17.sp),
                        color = TextSecondary
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            50 to "50 MB (Safe)",
                            100 to "100 MB",
                            25 to "25 MB",
                            0 to "0 MB (Total)"
                        ).forEach { (mb, label) ->
                            val isSelected = safetyBufferMb == mb
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isSelected) BrandBlue else SlateSurface)
                                    .border(
                                        1.dp,
                                        if (isSelected) BrandBlueLight else SlateBorder,
                                        RoundedCornerShape(8.dp)
                                    )
                                    .clickable { onSelectSafetyBuffer(mb) }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        fontSize = 11.sp
                                    ),
                                    color = if (isSelected) Color.White else TextSecondary
                                )
                            }
                        }
                    }
                }
            }

            if (storageStats.overWiperBytes > 0) {
                Spacer(modifier = Modifier.height(14.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(SlateSurfaceElevated)
                        .border(1.dp, BrandBlue.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                        .padding(16.dp)
                ) {
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(BrandBlue.copy(alpha = 0.15f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CleaningServices,
                                    contentDescription = null,
                                    tint = BrandBlueLight,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Residual Dummy Vault Present",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 14.sp
                                    ),
                                    color = TextPrimary
                                )
                                Text(
                                    text = "${StorageStats.formatBytes(storageStats.overWiperBytes)} occupied across ${storageStats.overWiperFileCount} files",
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                                    color = TextSecondary
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        OutlinedButton(
                            onClick = onPurgeResidualFiles,
                            enabled = !isPurging,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("purge_residual_button"),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = BrandBlueLight)
                        ) {
                            if (isPurging) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = BrandBlueLight
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Purging Dummy Vault...")
                            } else {
                                Icon(
                                    imageVector = Icons.Default.CleaningServices,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Purge Vault & Free Storage")
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Button(
                onClick = onStartOverwrite,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .testTag("start_overwrite_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = BrandBlue,
                    contentColor = Color.White
                )
            ) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Start Sanitization",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Safe & non-destructive: only fills unallocated free space. Your installed apps, photos, and system files will not be affected.",
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp, lineHeight = 16.sp),
                color = TextMuted,
                modifier = Modifier.padding(horizontal = 4.dp)
            )

            Spacer(modifier = Modifier.height(16.dp))
        }

        if (showPreFlightChecklist) {
            PreFlightChecklistModal(
                batteryStatus = batteryStatus,
                safetyBufferMb = safetyBufferMb,
                onSelectSafetyBuffer = onSelectSafetyBuffer,
                onConfirmStart = onConfirmPreFlightAndStart,
                onDismiss = onDismissPreFlightChecklist
            )
        }

        if (showStandardDialog) {
            AlertDialog(
                onDismissRequest = { showStandardDialog = false },
                containerColor = SlateSurfaceElevated,
                title = {
                    Text(
                        text = "Sanitization Algorithm",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        ),
                        color = TextPrimary
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        WipeStandard.entries.forEach { standard ->
                            val isSelected = standard == selectedStandard
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isSelected) BrandBlue.copy(alpha = 0.12f) else SlateSurface)
                                    .border(
                                        1.dp,
                                        if (isSelected) BrandBlueLight else SlateBorder,
                                        RoundedCornerShape(12.dp)
                                    )
                                    .clickable {
                                        onSelectStandard(standard)
                                        showStandardDialog = false
                                    }
                                    .padding(12.dp)
                            ) {
                                Row(verticalAlignment = Alignment.Top) {
                                    RadioButton(
                                        selected = isSelected,
                                        onClick = {
                                            onSelectStandard(standard)
                                            showStandardDialog = false
                                        },
                                        colors = RadioButtonDefaults.colors(selectedColor = BrandBlueLight)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        Text(
                                            text = standard.title,
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = if (isSelected) TextPrimary else TextSecondary
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = standard.description,
                                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                            color = TextMuted
                                        )
                                    }
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showStandardDialog = false }) {
                        Text("Done", color = BrandBlueLight, fontWeight = FontWeight.SemiBold)
                    }
                }
            )
        }

        if (showLowBatteryDialog) {
            AlertDialog(
                onDismissRequest = onDismissLowBatteryDialog,
                containerColor = SlateSurfaceElevated,
                titleContentColor = StatusWarning,
                textContentColor = TextSecondary,
                icon = {
                    Icon(
                        imageVector = Icons.Default.BatteryAlert,
                        contentDescription = null,
                        tint = StatusWarning,
                        modifier = Modifier.size(36.dp)
                    )
                },
                title = {
                    Text(
                        text = "Battery Below 30%",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                    )
                },
                text = {
                    Text(
                        text = "Your device battery is at ${batteryStatus.levelPercentage}%. Continuous flash writes consume noticeable power.\n\nWe advise connecting your charger. Proceed anyway?"
                    )
                },
                confirmButton = {
                    Button(
                        onClick = onProceedWithLowBattery,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = StatusWarning,
                            contentColor = SlateBackground
                        )
                    ) {
                        Text("Proceed Anyway", fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = onDismissLowBatteryDialog) {
                        Text("Plug in Charger First", color = BrandBlueLight)
                    }
                }
            )
        }
    }
}

@Composable
private fun StepIndicator(
    step: String,
    title: String,
    active: Boolean,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .padding(horizontal = 2.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (active) BrandBlue.copy(alpha = 0.18f) else Color.Transparent)
            .padding(vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "Step $step",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp
                ),
                color = if (active) BrandBlueLight else TextMuted
            )
            Text(
                text = title,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                    fontSize = 11.sp
                ),
                color = if (active) TextPrimary else TextSecondary
            )
        }
    }
}
