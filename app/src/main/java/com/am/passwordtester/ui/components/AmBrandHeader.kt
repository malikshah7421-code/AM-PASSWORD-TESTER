package com.am.passwordtester.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.am.passwordtester.ui.theme.CrimsonError
import com.am.passwordtester.ui.theme.CrimsonSurface
import com.am.passwordtester.ui.theme.CyanTelemetry
import com.am.passwordtester.ui.theme.DeepNavy
import com.am.passwordtester.ui.theme.ElectricBlue
import com.am.passwordtester.ui.theme.EmeraldSurface
import com.am.passwordtester.ui.theme.EmeraldVerified
import com.am.passwordtester.ui.theme.NavySurface
import com.am.passwordtester.ui.theme.SlateBorder
import com.am.passwordtester.ui.theme.TextPrimary
import com.am.passwordtester.ui.theme.TextSecondary
import com.example.R

@Composable
fun AmBrandHeader(
    isWifiEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        NavySurface,
                        DeepNavy,
                        ElectricBlue.copy(alpha = 0.16f)
                    )
                )
            )
            .border(1.dp, SlateBorder, RoundedCornerShape(20.dp))
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.am_wifi_icon_1796414347702),
                    contentDescription = "AM Password Tester logo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .border(1.dp, ElectricBlue.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = stringResource(R.string.brand_header_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = stringResource(R.string.brand_header_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = CyanTelemetry,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "100% Offline • No Internet Required",
                        style = MaterialTheme.typography.labelSmall,
                        color = EmeraldVerified,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(if (isWifiEnabled) EmeraldSurface else CrimsonSurface)
                    .border(
                        1.dp,
                        if (isWifiEnabled) EmeraldVerified.copy(alpha = 0.6f)
                        else CrimsonError.copy(alpha = 0.6f),
                        CircleShape
                    )
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Icon(
                    imageVector = if (isWifiEnabled) Icons.Rounded.Wifi else Icons.Rounded.WifiOff,
                    contentDescription = if (isWifiEnabled) "Wi-Fi On" else "Wi-Fi Off",
                    tint = if (isWifiEnabled) EmeraldVerified else CrimsonError,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (isWifiEnabled) "Wi-Fi ON" else "Wi-Fi OFF",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isWifiEnabled) EmeraldVerified else CrimsonError
                )
            }
        }
    }
}
