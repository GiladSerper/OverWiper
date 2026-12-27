package com.overwiper.android.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryAlert
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BatteryFull
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.overwiper.android.ui.theme.SlateBorder
import com.overwiper.android.ui.theme.SlateSurfaceElevated
import com.overwiper.android.ui.theme.StatusAlert
import com.overwiper.android.ui.theme.StatusSuccess
import com.overwiper.android.ui.theme.StatusWarning
import com.overwiper.android.ui.theme.TextPrimary
import com.overwiper.android.util.BatteryStatus

@Composable
fun BatteryBadge(
    batteryStatus: BatteryStatus,
    modifier: Modifier = Modifier
) {
    val (color, icon) = when {
        batteryStatus.isCharging || batteryStatus.isPlugged -> Pair(StatusSuccess, Icons.Default.BatteryChargingFull)
        batteryStatus.levelPercentage < 20 -> Pair(StatusAlert, Icons.Default.BatteryAlert)
        batteryStatus.levelPercentage < 30 -> Pair(StatusWarning, Icons.Default.BatteryAlert)
        else -> Pair(StatusSuccess, Icons.Default.BatteryFull)
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(SlateSurfaceElevated)
            .border(1.dp, SlateBorder, RoundedCornerShape(20.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = "Battery Status",
            tint = color,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = "${batteryStatus.levelPercentage}%",
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.sp
            ),
            color = TextPrimary
        )
        if (batteryStatus.isCharging) {
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = "AC",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp
                ),
                color = StatusSuccess
            )
        }
    }
}
