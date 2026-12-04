package com.am.passwordtester.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Router
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.am.passwordtester.domain.DiscoveredWifiNetwork
import com.am.passwordtester.ui.theme.CyanTelemetry
import com.am.passwordtester.ui.theme.ElectricBlue
import com.am.passwordtester.ui.theme.EmeraldSurface
import com.am.passwordtester.ui.theme.EmeraldVerified
import com.am.passwordtester.ui.theme.NavySurface
import com.am.passwordtester.ui.theme.NavySurfaceElevated
import com.am.passwordtester.ui.theme.NavySurfaceHighlight
import com.am.passwordtester.ui.theme.SlateBorder
import com.am.passwordtester.ui.theme.TextMuted
import com.am.passwordtester.ui.theme.TextPrimary
import com.am.passwordtester.ui.theme.TextSecondary
import com.am.passwordtester.utils.WifiFormatters

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NetworkCard(
    network: DiscoveredWifiNetwork,
    isSelected: Boolean,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier
) {
    val borderColor by animateColorAsState(
        targetValue = when {
            isSelected -> ElectricBlue
            network.isConnected -> EmeraldVerified.copy(alpha = 0.65f)
            else -> SlateBorder
        },
        label = "networkCardBorder"
    )

    val containerColor by animateColorAsState(
        targetValue = when {
            isSelected -> NavySurfaceHighlight
            network.isConnected -> NavySurfaceElevated
            else -> NavySurface
        },
        label = "networkCardBg"
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .border(
                width = if (isSelected) 1.5.dp else 1.dp,
                color = borderColor,
                shape = RoundedCornerShape(18.dp)
            )
            .clickable(onClick = onSelect)
            .testTag("network_card_${network.bssid}"),
        color = containerColor,
        shape = RoundedCornerShape(18.dp),
        tonalElevation = if (isSelected) 6.dp else 2.dp
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (isSelected) ElectricBlue.copy(alpha = 0.22f)
                                else NavySurfaceElevated
                            )
                            .border(
                                1.dp,
                                if (isSelected) ElectricBlue.copy(alpha = 0.5f) else SlateBorder,
                                RoundedCornerShape(12.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Router,
                            contentDescription = null,
                            tint = if (network.isConnected) EmeraldVerified else CyanTelemetry,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = network.ssid,
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (network.isConnected) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = "Connected",
                                    tint = EmeraldVerified,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        Text(
                            text = "BSSID ${network.bssid}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.width(10.dp))

                Column(horizontalAlignment = Alignment.End) {
                    SignalStrengthIndicator(
                        signalLevel = network.signalLevel,
                        rssiDbm = network.rssiDbm
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${network.rssiDbm} dBm",
                        style = MaterialTheme.typography.labelSmall,
                        color = signalQualityColor(network.signalLevel)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                InfoChip(
                    text = network.securityType.displayLabel,
                    icon = if (network.securityType.isEncrypted) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                    tint = if (network.securityType.supportsPasswordTest) CyanTelemetry else TextSecondary
                )
                InfoChip(
                    text = "${network.band.displayLabel} • Ch ${network.channelNumber} (${network.frequencyMhz} MHz)",
                    tint = TextSecondary
                )
                InfoChip(
                    text = WifiFormatters.rssiToQualityText(network.rssiDbm),
                    tint = signalQualityColor(network.signalLevel)
                )
                if (network.isConnected) {
                    InfoChip(
                        text = "Connected",
                        tint = EmeraldVerified,
                        background = EmeraldSurface
                    )
                } else {
                    InfoChip(
                        text = "Available",
                        tint = ElectricBlue
                    )
                }
                if (network.duplicateApCount > 1) {
                    InfoChip(
                        text = "${network.duplicateApCount} APs",
                        tint = CyanTelemetry
                    )
                }
                if (network.hotspotHint != null) {
                    InfoChip(
                        text = network.hotspotHint,
                        tint = CyanTelemetry
                    )
                }
            }
        }
    }
}

@Composable
fun InfoChip(
    text: String,
    tint: androidx.compose.ui.graphics.Color,
    background: androidx.compose.ui.graphics.Color = NavySurfaceElevated,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(background)
            .border(1.dp, SlateBorder, RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(12.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = tint
        )
    }
}
