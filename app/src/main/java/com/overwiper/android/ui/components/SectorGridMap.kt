package com.overwiper.android.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.overwiper.android.ui.theme.BrandBlue
import com.overwiper.android.ui.theme.BrandBlueLight
import com.overwiper.android.ui.theme.SlateBorder
import com.overwiper.android.ui.theme.SlateSurfaceElevated
import com.overwiper.android.ui.theme.StatusSuccess
import com.overwiper.android.ui.theme.TextPrimary
import com.overwiper.android.ui.theme.TextSecondary
import kotlin.math.roundToInt

/**
 * Interactive Storage Sector Grid Map (10x10 logical representation).
 * - First N sectors: System & Apps (Slate gray)
 * - Remaining sectors: Free space that fills up dynamically as OverWiper saturates storage.
 */
@Composable
fun SectorGridMap(
    systemPercent: Float,
    saturationPercent: Float,
    isVerifying: Boolean = false,
    modifier: Modifier = Modifier
) {
    val animatedSaturation by animateFloatAsState(
        targetValue = saturationPercent.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 450, easing = FastOutSlowInEasing),
        label = "animatedSaturation"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "activeBlockPulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.95f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(600, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseScale"
    )

    val totalBlocks = 100
    val systemBlocksCount = (systemPercent.coerceIn(0.05f, 0.85f) * totalBlocks).roundToInt()
    val freeBlocksCount = totalBlocks - systemBlocksCount
    val filledFreeBlocksCount = (animatedSaturation * freeBlocksCount).roundToInt()
    val activeBlockIndex = systemBlocksCount + filledFreeBlocksCount

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(SlateSurfaceElevated)
            .border(1.dp, SlateBorder, RoundedCornerShape(16.dp))
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Flash Sector Matrix",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    ),
                    color = TextPrimary
                )
                Text(
                    text = if (isVerifying) "Verifying block SHA-256 hashes..." else "Overwriting unallocated clusters",
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                    color = if (isVerifying) StatusSuccess else BrandBlueLight
                )
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (isVerifying) StatusSuccess.copy(alpha = 0.15f) else BrandBlue.copy(alpha = 0.15f))
                    .border(
                        1.dp,
                        if (isVerifying) StatusSuccess.copy(alpha = 0.4f) else BrandBlueLight.copy(alpha = 0.4f),
                        RoundedCornerShape(10.dp)
                    )
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(
                    text = "${(animatedSaturation * 100).toInt()}%",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp
                    ),
                    color = if (isVerifying) StatusSuccess else TextPrimary
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            for (row in 0 until 10) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    for (col in 0 until 10) {
                        val index = row * 10 + col
                        SectorBlock(
                            isSystem = index < systemBlocksCount,
                            isFilled = index >= systemBlocksCount && index < (systemBlocksCount + filledFreeBlocksCount),
                            isActive = index == activeBlockIndex && animatedSaturation < 0.999f,
                            isVerifying = isVerifying,
                            pulseScale = pulseScale,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            LegendPill(
                color = Color(0xFF334155),
                label = "System ($systemBlocksCount%)"
            )
            LegendPill(
                color = if (isVerifying) StatusSuccess else BrandBlue,
                label = "Sanitized ($filledFreeBlocksCount%)"
            )
            LegendPill(
                color = Color(0xFF1E293B),
                label = "Remaining (${(freeBlocksCount - filledFreeBlocksCount).coerceAtLeast(0)}%)"
            )
        }
    }
}

@Composable
private fun SectorBlock(
    isSystem: Boolean,
    isFilled: Boolean,
    isActive: Boolean,
    isVerifying: Boolean,
    pulseScale: Float,
    modifier: Modifier = Modifier
) {
    val targetColor = when {
        isSystem -> Color(0xFF334155)
        isFilled -> if (isVerifying) StatusSuccess else BrandBlue
        isActive -> BrandBlueLight
        else -> Color(0xFF161F2E)
    }

    val animatedColor by animateColorAsState(
        targetValue = targetColor,
        animationSpec = tween(durationMillis = 300),
        label = "blockColor"
    )

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .scale(if (isActive) pulseScale else 1f)
            .clip(RoundedCornerShape(3.dp))
            .background(animatedColor)
            .border(
                0.5.dp,
                if (isActive) BrandBlueLight else if (isFilled) BrandBlue.copy(alpha = 0.5f) else Color(0xFF202A3C),
                RoundedCornerShape(3.dp)
            )
    )
}

@Composable
private fun LegendPill(
    color: Color,
    label: String
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
            color = TextSecondary
        )
    }
}
