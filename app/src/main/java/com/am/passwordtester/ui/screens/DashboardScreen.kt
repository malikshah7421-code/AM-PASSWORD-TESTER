package com.am.passwordtester.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.LocationOff
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.am.passwordtester.domain.DiscoveredWifiNetwork
import com.am.passwordtester.domain.NetworkFilter
import com.am.passwordtester.ui.components.AmBrandHeader
import com.am.passwordtester.ui.components.InfoChip
import com.am.passwordtester.ui.components.NetworkCard
import com.am.passwordtester.ui.theme.AmberSurface
import com.am.passwordtester.ui.theme.AmberWarning
import com.am.passwordtester.ui.theme.CrimsonError
import com.am.passwordtester.ui.theme.CrimsonSurface
import com.am.passwordtester.ui.theme.CyanTelemetry
import com.am.passwordtester.ui.theme.ElectricBlue
import com.am.passwordtester.ui.theme.EmeraldSurface
import com.am.passwordtester.ui.theme.EmeraldVerified
import com.am.passwordtester.ui.theme.NavySurface
import com.am.passwordtester.ui.theme.NavySurfaceElevated
import com.am.passwordtester.ui.theme.SlateBorder
import com.am.passwordtester.ui.theme.SlateBorderStrong
import com.am.passwordtester.ui.theme.TextMuted
import com.am.passwordtester.ui.theme.TextPrimary
import com.am.passwordtester.ui.theme.TextSecondary
import com.am.passwordtester.utils.WifiFormatters
import com.am.passwordtester.viewmodel.MainUiState
import com.example.R

@Composable
fun DashboardScreen(
    uiState: MainUiState,
    onScanClick: () -> Unit,
    onRefreshClick: () -> Unit,
    onEnableWifiClick: () -> Unit,
    onRequestPermissionsClick: () -> Unit,
    onOpenAppSettingsClick: () -> Unit,
    onEnableLocationClick: () -> Unit,
    onFilterSelected: (NetworkFilter) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onNetworkClick: (DiscoveredWifiNetwork) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            AmBrandHeader(isWifiEnabled = uiState.permissionSnapshot.isWifiEnabled)
        }

        // Telemetry Summary Cards
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricTile(
                    title = "Networks Found",
                    value = uiState.allDiscoveredNetworks.size.toString(),
                    subtitle = if (uiState.lastScanTimestamp != null) {
                        "Updated ${WifiFormatters.formatShortTime(uiState.lastScanTimestamp)}"
                    } else {
                        "Awaiting scan"
                    },
                    accent = CyanTelemetry,
                    modifier = Modifier.weight(1f)
                )

                val activeConn = uiState.activeConnection
                MetricTile(
                    title = "Current Status",
                    value = if (activeConn.isWifiConnected) "Connected" else "Idle",
                    subtitle = activeConn.ssid
                        ?: if (uiState.permissionSnapshot.isWifiEnabled) "No active Wi-Fi link" else "Wi-Fi disabled",
                    accent = if (activeConn.isWifiConnected) EmeraldVerified else TextSecondary,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Active Wi-Fi Details Card (if currently connected)
        if (uiState.activeConnection.isWifiConnected) {
            item {
                val conn = uiState.activeConnection
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = EmeraldSurface.copy(alpha = 0.7f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, EmeraldVerified.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = EmeraldVerified,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Active Wi-Fi Link: ${conn.ssid ?: "Unknown SSID"}",
                                style = MaterialTheme.typography.titleSmall,
                                color = EmeraldVerified,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = buildString {
                                append(if (conn.isValidated) "Local Link Verified (WAN Online)" else "Local Wi-Fi Link Active (Offline Ready)")
                                conn.linkSpeedMbps?.let { append(" • ${it} Mbps") }
                                conn.frequencyMhz?.let { append(" • ${WifiFormatters.frequencyToBand(it).displayLabel}") }
                                conn.ipAddress?.let { append(" • IP $it") }
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPrimary
                        )
                    }
                }
            }
        }

        // Wi-Fi Disabled Banner
        if (!uiState.permissionSnapshot.isWifiEnabled) {
            item {
                ActionNoticeCard(
                    title = "Wi-Fi Radio Disabled",
                    message = stringResource(R.string.wifi_disabled_message),
                    buttonText = stringResource(R.string.action_enable_wifi),
                    icon = Icons.Rounded.WifiOff,
                    accent = CrimsonError,
                    background = CrimsonSurface,
                    buttonTag = "enable_wifi_button",
                    onActionClick = onEnableWifiClick
                )
            }
        }

        // Permission Gate Card
        if (!uiState.permissionSnapshot.allRequiredPermissionsGranted) {
            item {
                val permanentlyDenied = uiState.permissionSnapshot.isPermanentlyDenied
                ActionNoticeCard(
                    title = "Wi-Fi & Location Permissions Required",
                    message = if (permanentlyDenied) {
                        "Permissions were permanently denied. Open Android App Settings to allow Nearby Wi-Fi Devices and Location access so AM Password Tester can discover nearby routers."
                    } else {
                        "Android requires Nearby Wi-Fi Devices and Location permission to read wireless SSIDs, signal strengths, and security protocols."
                    },
                    buttonText = if (permanentlyDenied) "Open App Settings" else "Grant Permissions",
                    icon = Icons.Rounded.Security,
                    accent = AmberWarning,
                    background = AmberSurface,
                    buttonTag = "grant_permissions_button",
                    onActionClick = if (permanentlyDenied) onOpenAppSettingsClick else onRequestPermissionsClick
                )
            }
        }

        // Location Services Disabled Card
        if (uiState.permissionSnapshot.allRequiredPermissionsGranted && !uiState.permissionSnapshot.isLocationEnabled) {
            item {
                ActionNoticeCard(
                    title = "Location Services Off",
                    message = "Android OS restricts Wi-Fi scan results while system Location Services are turned off. Enable Location Services to discover nearby networks.",
                    buttonText = "Enable Location",
                    icon = Icons.Rounded.LocationOff,
                    accent = AmberWarning,
                    background = AmberSurface,
                    buttonTag = "enable_location_button",
                    onActionClick = onEnableLocationClick
                )
            }
        }

        // Scan & Refresh Controls
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onScanClick,
                    enabled = !uiState.isScanning,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ElectricBlue,
                        contentColor = TextPrimary
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("scan_networks_button")
                ) {
                    if (uiState.isScanning) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = TextPrimary,
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Scanning...", style = MaterialTheme.typography.labelLarge)
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Radar,
                            contentDescription = null,
                            modifier = Modifier.size(19.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.action_scan_networks),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }

                OutlinedButton(
                    onClick = onRefreshClick,
                    shape = RoundedCornerShape(14.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, SlateBorderStrong),
                    modifier = Modifier
                        .height(50.dp)
                        .testTag("refresh_networks_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = stringResource(R.string.action_refresh),
                        tint = CyanTelemetry,
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.action_refresh),
                        color = CyanTelemetry,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }

        // Scan Status / Throttling Notice
        item {
            AnimatedVisibility(visible = !uiState.scanStatusBanner.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (uiState.isThrottled) AmberSurface else NavySurfaceElevated,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            1.dp,
                            if (uiState.isThrottled) AmberWarning.copy(alpha = 0.5f) else SlateBorder,
                            RoundedCornerShape(12.dp)
                        )
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = if (uiState.isThrottled) AmberWarning else CyanTelemetry,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = uiState.scanStatusBanner.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPrimary
                        )
                    }
                }
            }
        }

        // Search & Filter Bar
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = uiState.searchQuery,
                    onValueChange = onSearchQueryChange,
                    singleLine = true,
                    placeholder = {
                        Text(
                            "Search SSID, BSSID, or security...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextMuted
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = TextSecondary
                        )
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ElectricBlue,
                        unfocusedBorderColor = SlateBorder,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedContainerColor = NavySurface,
                        unfocusedContainerColor = NavySurface
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("network_search_input")
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    NetworkFilter.entries.forEach { filter ->
                        val selected = uiState.selectedFilter == filter
                        FilterChip(
                            selected = selected,
                            onClick = { onFilterSelected(filter) },
                            label = {
                                Text(
                                    text = filter.label,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ElectricBlue.copy(alpha = 0.25f),
                                selectedLabelColor = CyanTelemetry,
                                containerColor = NavySurface,
                                labelColor = TextSecondary
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = SlateBorder,
                                selectedBorderColor = ElectricBlue
                            )
                        )
                    }
                }
            }
        }

        // Section Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Nearby Wi-Fi Networks",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
                InfoChip(
                    text = "${uiState.filteredNetworks.size} shown",
                    tint = CyanTelemetry
                )
            }
        }

        // Empty State or Discovered Networks List
        if (uiState.filteredNetworks.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = NavySurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, SlateBorder, RoundedCornerShape(18.dp))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Wifi,
                            contentDescription = null,
                            tint = TextMuted,
                            modifier = Modifier.size(40.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = if (!uiState.permissionSnapshot.isWifiEnabled) {
                                stringResource(R.string.wifi_disabled_message)
                            } else if (!uiState.permissionSnapshot.allRequiredPermissionsGranted) {
                                "Grant Wi-Fi and Location permissions above to inspect nearby networks."
                            } else {
                                "No nearby networks matched. Tap 'Scan Networks' to query the Wi-Fi hardware."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                }
            }
        } else {
            items(
                items = uiState.filteredNetworks,
                key = { it.id }
            ) { network ->
                NetworkCard(
                    network = network,
                    isSelected = uiState.selectedNetwork?.id == network.id,
                    onSelect = { onNetworkClick(network) }
                )
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun MetricTile(
    title: String,
    value: String,
    subtitle: String,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(NavySurface)
            .border(1.dp, SlateBorder, RoundedCornerShape(16.dp))
            .padding(14.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            color = TextSecondary
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.headlineSmall,
            color = accent,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = TextMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ActionNoticeCard(
    title: String,
    message: String,
    buttonText: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: androidx.compose.ui.graphics.Color,
    background: androidx.compose.ui.graphics.Color,
    buttonTag: String,
    onActionClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = background,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, accent.copy(alpha = 0.5f), RoundedCornerShape(18.dp))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = accent
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = TextPrimary
            )
            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = onActionClick,
                colors = ButtonDefaults.buttonColors(
                    containerColor = accent,
                    contentColor = com.am.passwordtester.ui.theme.ObsidianBlack
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag(buttonTag)
            ) {
                Text(
                    text = buttonText,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
