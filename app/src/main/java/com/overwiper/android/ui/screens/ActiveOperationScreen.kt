package com.overwiper.android.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.HourglassBottom
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.overwiper.android.model.OverwriteState
import com.overwiper.android.model.StorageStats
import com.overwiper.android.ui.components.MetricHudCard
import com.overwiper.android.ui.components.SectorGridMap
import com.overwiper.android.ui.theme.BrandBlue
import com.overwiper.android.ui.theme.BrandBlueLight
import com.overwiper.android.ui.theme.SlateBackground
import com.overwiper.android.ui.theme.SlateBorder
import com.overwiper.android.ui.theme.SlateSurfaceElevated
import com.overwiper.android.ui.theme.StatusAlert
import com.overwiper.android.ui.theme.StatusSuccess
import com.overwiper.android.ui.theme.StatusWarning
import com.overwiper.android.ui.theme.TextMuted
import com.overwiper.android.ui.theme.TextPrimary
import com.overwiper.android.ui.theme.TextSecondary

@Composable
fun ActiveOperationScreen(
    state: OverwriteState.Running,
    showAbortDialog: Boolean,
    onRequestAbort: () -> Unit,
    onDismissAbortDialog: () -> Unit,
    onConfirmAbort: (purgeFilesNow: Boolean) -> Unit,
    modifier: Modifier = Modifier,
    systemPercent: Float = 0.35f
) {
    val scrollState = rememberScrollState()

    val animatedPercent by animateFloatAsState(
        targetValue = state.saturationPercent.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 450, easing = FastOutSlowInEasing),
        label = "animatedSaturationPercent"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "liveIndicator")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.25f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseScale"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(SlateBackground)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(30.dp))
                    .background(if (state.isVerifying) StatusSuccess.copy(alpha = 0.12f) else BrandBlue.copy(alpha = 0.12f))
                    .border(
                        1.dp,
                        if (state.isVerifying) StatusSuccess.copy(alpha = 0.35f) else BrandBlue.copy(alpha = 0.35f),
                        RoundedCornerShape(30.dp)
                    )
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .scale(pulseScale)
                        .clip(CircleShape)
                        .background(if (state.isVerifying) StatusSuccess else BrandBlueLight)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (state.isVerifying) "VERIFYING SANITIZED SECTORS" else "OVERWRITING UNALLOCATED SPACE",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp
                    ),
                    color = if (state.isVerifying) StatusSuccess else BrandBlueLight
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            SectorGridMap(
                systemPercent = systemPercent,
                saturationPercent = animatedPercent,
                isVerifying = state.isVerifying,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(16.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(SlateSurfaceElevated)
                    .border(1.dp, SlateBorder, RoundedCornerShape(14.dp))
                    .padding(14.dp)
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Tune,
                                contentDescription = null,
                                tint = BrandBlueLight,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = state.standard.title,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = BrandBlueLight
                            )
                        }
                        if (state.totalPasses > 1) {
                            Text(
                                text = "Pass ${state.currentPass} of ${state.totalPasses}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp
                                ),
                                color = StatusWarning
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = state.phaseDescription,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        color = TextPrimary
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Block: ${state.currentFileName} (#${state.filesWrittenCount})",
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                            color = TextSecondary
                        )
                        Text(
                            text = "Chunk: ${StorageStats.formatBytes(state.currentChunkSizeBytes)}",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            color = TextMuted
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricHudCard(
                    title = "Remaining Free",
                    value = StorageStats.formatBytes(state.currentFreeSpaceBytes),
                    icon = Icons.Default.Storage,
                    accentColor = StatusWarning,
                    subValue = "Draining to safe threshold",
                    modifier = Modifier.weight(1f)
                )

                MetricHudCard(
                    title = "Write Speed",
                    value = StorageStats.formatSpeed(state.currentSpeedBytesPerSec),
                    icon = Icons.Default.Speed,
                    accentColor = BrandBlueLight,
                    subValue = "Throughput rate",
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricHudCard(
                    title = "Estimated Time",
                    value = if (state.estimatedRemainingMillis > 0) {
                        StorageStats.formatDuration(state.estimatedRemainingMillis)
                    } else if (state.isVerifying) {
                        "Finalizing..."
                    } else {
                        "Calculating..."
                    },
                    icon = Icons.Default.Timer,
                    accentColor = StatusSuccess,
                    subValue = "Dynamic calculation",
                    modifier = Modifier.weight(1f)
                )

                MetricHudCard(
                    title = "Time Elapsed",
                    value = StorageStats.formatDuration(state.elapsedMillis),
                    icon = Icons.Default.HourglassBottom,
                    accentColor = TextSecondary,
                    subValue = "Active session",
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            OutlinedButton(
                onClick = onRequestAbort,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("cancel_overwrite_button"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = StatusAlert
                ),
                border = BorderStroke(1.dp, StatusAlert.copy(alpha = 0.5f))
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Cancel Sanitization",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "Protected by Android Foreground Service. You can lock your screen or switch apps safely.",
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                color = TextMuted,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (showAbortDialog) {
        AlertDialog(
            onDismissRequest = onDismissAbortDialog,
            icon = {
                Icon(
                    imageVector = Icons.Default.Warning,
                    contentDescription = null,
                    tint = StatusWarning,
                    modifier = Modifier.size(28.dp)
                )
            },
            title = {
                Text(
                    text = "Stop Sanitization?",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = TextPrimary
                )
            },
            text = {
                Text(
                    text = "Stopping now will halt writes. Dummy files written so far (${state.filesWrittenCount} files) are currently occupying space.\n\nWould you like to keep the dummy files (for manual factory reset) or purge them immediately to free up space?",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = { onConfirmAbort(true) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = StatusAlert,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.testTag("abort_and_purge_button")
                ) {
                    Text("Purge & Free Space")
                }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = onDismissAbortDialog) {
                        Text("Continue Writing", color = BrandBlueLight)
                    }
                    TextButton(
                        onClick = { onConfirmAbort(false) },
                        modifier = Modifier.testTag("abort_and_keep_button")
                    ) {
                        Text("Keep Files", color = TextSecondary)
                    }
                }
            },
            containerColor = SlateSurfaceElevated,
            shape = RoundedCornerShape(16.dp)
        )
    }
}
