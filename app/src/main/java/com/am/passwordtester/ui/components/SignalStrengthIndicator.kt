package com.am.passwordtester.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.am.passwordtester.ui.theme.AmberWarning
import com.am.passwordtester.ui.theme.CrimsonError
import com.am.passwordtester.ui.theme.CyanTelemetry
import com.am.passwordtester.ui.theme.EmeraldVerified
import com.am.passwordtester.ui.theme.SlateBorderStrong

@Composable
fun SignalStrengthIndicator(
    signalLevel: Int,
    rssiDbm: Int,
    modifier: Modifier = Modifier
) {
    val activeColor = when {
        signalLevel >= 4 -> EmeraldVerified
        signalLevel == 3 -> CyanTelemetry
        signalLevel == 2 -> AmberWarning
        else -> CrimsonError
    }

    Canvas(
        modifier = modifier
            .size(width = 30.dp, height = 22.dp)
            .semantics {
                contentDescription = "Signal strength level $signalLevel of 4, $rssiDbm dBm"
            }
    ) {
        val barCount = 4
        val gap = size.width * 0.12f
        val barWidth = (size.width - gap * (barCount - 1)) / barCount
        val cornerRadius = CornerRadius(barWidth * 0.45f, barWidth * 0.45f)

        for (i in 0 until barCount) {
            val heightFraction = 0.30f + (i * 0.23f)
            val barHeight = size.height * heightFraction
            val left = i * (barWidth + gap)
            val top = size.height - barHeight
            val isLit = (i + 1) <= signalLevel.coerceIn(0, 4)

            drawRoundRect(
                color = if (isLit) activeColor else SlateBorderStrong.copy(alpha = 0.45f),
                topLeft = Offset(left, top),
                size = Size(barWidth, barHeight),
                cornerRadius = cornerRadius
            )
        }
    }
}

fun signalQualityColor(signalLevel: Int): Color {
    return when {
        signalLevel >= 4 -> EmeraldVerified
        signalLevel == 3 -> CyanTelemetry
        signalLevel == 2 -> AmberWarning
        else -> CrimsonError
    }
}
