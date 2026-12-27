package com.overwiper.android.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.overwiper.android.model.StorageStats
import com.overwiper.android.ui.theme.BrandBlue
import com.overwiper.android.ui.theme.BrandBlueLight
import com.overwiper.android.ui.theme.TextMuted
import com.overwiper.android.ui.theme.TextPrimary
import com.overwiper.android.ui.theme.TextSecondary

@Composable
fun StorageVisualBar(
    stats: StorageStats,
    modifier: Modifier = Modifier
) {
    val nonOverWiperUsedBytes = (stats.usedBytes - stats.overWiperBytes).coerceAtLeast(0L)
    val total = if (stats.totalBytes > 0) stats.totalBytes.toFloat() else 1f

    val userRatio = (nonOverWiperUsedBytes.toFloat() / total).coerceIn(0f, 1f)
    val overWiperRatio = (stats.overWiperBytes.toFloat() / total).coerceIn(0f, 1f)

    val animatedUserRatio by animateFloatAsState(
        targetValue = userRatio,
        animationSpec = tween(durationMillis = 500),
        label = "userRatio"
    )
    val animatedOverWiperRatio by animateFloatAsState(
        targetValue = overWiperRatio,
        animationSpec = tween(durationMillis = 500),
        label = "overWiperRatio"
    )

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.Bottom,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = StorageStats.formatBytes(stats.availableBytes),
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 28.sp,
                    letterSpacing = (-0.5).sp
                ),
                color = TextPrimary
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "free of ${StorageStats.formatBytes(stats.totalBytes)}",
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                color = TextSecondary,
                modifier = Modifier.padding(bottom = 4.dp)
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(12.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(Color(0xFF1E293B))
        ) {
            Row(modifier = Modifier.matchParentSize()) {
                if (animatedUserRatio > 0.001f) {
                    Box(
                        modifier = Modifier
                            .weight(animatedUserRatio)
                            .fillMaxHeight()
                            .background(Color(0xFF475569))
                    )
                }
                if (animatedOverWiperRatio > 0.001f) {
                    Box(
                        modifier = Modifier
                            .weight(animatedOverWiperRatio)
                            .fillMaxHeight()
                            .background(BrandBlue)
                    )
                }
                val remainingWeight = (1f - (animatedUserRatio + animatedOverWiperRatio)).coerceAtLeast(0f)
                if (remainingWeight > 0.001f) {
                    Box(
                        modifier = Modifier
                            .weight(remainingWeight)
                            .fillMaxHeight()
                            .background(BrandBlueLight)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            StorageLegendItem(
                color = Color(0xFF475569),
                label = "System & Apps",
                value = StorageStats.formatBytes(nonOverWiperUsedBytes)
            )

            if (stats.overWiperBytes > 0) {
                StorageLegendItem(
                    color = BrandBlue,
                    label = "OverWiper Vault",
                    value = StorageStats.formatBytes(stats.overWiperBytes)
                )
            }

            StorageLegendItem(
                color = BrandBlueLight,
                label = "Unallocated Free",
                value = StorageStats.formatBytes(stats.availableBytes),
                highlight = true
            )
        }
    }
}

@Composable
private fun StorageLegendItem(
    color: Color,
    label: String,
    value: String,
    highlight: Boolean = false
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Column {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                color = TextMuted
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (highlight) FontWeight.Bold else FontWeight.Medium,
                    fontSize = 12.sp
                ),
                color = if (highlight) TextPrimary else TextSecondary
            )
        }
    }
}
