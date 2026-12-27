package com.overwiper.android.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.overwiper.android.ui.theme.BrandBlue
import com.overwiper.android.ui.theme.BrandBlueLight
import com.overwiper.android.ui.theme.SlateBorder
import com.overwiper.android.ui.theme.SlateSurfaceElevated
import com.overwiper.android.ui.theme.StatusWarning
import com.overwiper.android.ui.theme.TextMuted
import com.overwiper.android.ui.theme.TextPrimary

/**
 * Brand logo for OverWiper:
 * A flash memory storage chip with gold contacts and a diagonal eraser sweep.
 */
@Composable
fun OverWiperGlyph(
    size: Dp = 36.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height

        // Flash Chip Body (with beveled top-right notch)
        val chipPath = Path().apply {
            moveTo(w * 0.28f, h * 0.12f)
            lineTo(w * 0.64f, h * 0.12f)
            lineTo(w * 0.78f, h * 0.26f)
            lineTo(w * 0.78f, h * 0.82f)
            cubicTo(w * 0.78f, h * 0.88f, w * 0.73f, h * 0.90f, w * 0.68f, h * 0.90f)
            lineTo(w * 0.32f, h * 0.90f)
            cubicTo(w * 0.26f, h * 0.90f, w * 0.22f, h * 0.88f, w * 0.22f, h * 0.82f)
            lineTo(w * 0.22f, h * 0.18f)
            cubicTo(w * 0.22f, h * 0.12f, w * 0.26f, h * 0.12f, w * 0.28f, h * 0.12f)
            close()
        }

        drawPath(
            path = chipPath,
            color = BrandBlue,
            style = Fill
        )

        // 3 Hardware Contact Pins (Top)
        val pinY = h * 0.18f
        val pinH = h * 0.16f
        val pinW = w * 0.08f
        val pinRadius = CornerRadius(w * 0.02f, w * 0.02f)

        drawRoundRect(
            color = StatusWarning,
            topLeft = Offset(w * 0.30f, pinY),
            size = Size(pinW, pinH),
            cornerRadius = pinRadius
        )
        drawRoundRect(
            color = StatusWarning,
            topLeft = Offset(w * 0.44f, pinY),
            size = Size(pinW, pinH),
            cornerRadius = pinRadius
        )
        drawRoundRect(
            color = StatusWarning,
            topLeft = Offset(w * 0.58f, pinY + h * 0.04f),
            size = Size(pinW, pinH - h * 0.04f),
            cornerRadius = pinRadius
        )

        // Dynamic Eraser Sweep across bottom half
        val sweepPath = Path().apply {
            moveTo(w * 0.22f, h * 0.76f)
            lineTo(w * 0.60f, h * 0.48f)
            lineTo(w * 0.78f, h * 0.56f)
            lineTo(w * 0.44f, h * 0.90f)
            lineTo(w * 0.32f, h * 0.90f)
            cubicTo(w * 0.26f, h * 0.90f, w * 0.22f, h * 0.88f, w * 0.22f, h * 0.82f)
            close()
        }
        drawPath(
            path = sweepPath,
            color = BrandBlueLight,
            style = Fill
        )

        // Clean White Zero-Fill / Wipe Highlight
        val whiteAccent = Path().apply {
            moveTo(w * 0.22f, h * 0.70f)
            lineTo(w * 0.56f, h * 0.46f)
            lineTo(w * 0.62f, h * 0.47f)
            lineTo(w * 0.28f, h * 0.76f)
            close()
        }
        drawPath(
            path = whiteAccent,
            color = Color.White,
            style = Fill
        )

        // Clean Zero-Fill Core
        drawCircle(
            color = Color.White,
            radius = w * 0.08f,
            center = Offset(w * 0.50f, h * 0.70f)
        )
        drawCircle(
            color = BrandBlueLight,
            radius = w * 0.04f,
            center = Offset(w * 0.50f, h * 0.70f)
        )
    }
}

/**
 * Top App Bar Brand Header.
 */
@Composable
fun BrandHeader(
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(SlateSurfaceElevated)
                .border(1.dp, SlateBorder, RoundedCornerShape(12.dp))
                .padding(6.dp),
            contentAlignment = Alignment.Center
        ) {
            OverWiperGlyph(size = 30.dp)
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column {
            Text(
                text = "OverWiper",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    letterSpacing = (-0.3).sp
                ),
                color = TextPrimary
            )
            Text(
                text = "Secure Flash Storage Sanitizer",
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                color = TextMuted
            )
        }
    }
}
