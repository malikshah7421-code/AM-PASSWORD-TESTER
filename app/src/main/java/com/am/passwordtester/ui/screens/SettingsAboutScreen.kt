package com.am.passwordtester.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.am.passwordtester.domain.AppSettings
import com.am.passwordtester.ui.theme.CrimsonError
import com.am.passwordtester.ui.theme.CyanTelemetry
import com.am.passwordtester.ui.theme.ElectricBlue
import com.am.passwordtester.ui.theme.EmeraldVerified
import com.am.passwordtester.ui.theme.NavySurface
import com.am.passwordtester.ui.theme.NavySurfaceElevated
import com.am.passwordtester.ui.theme.SlateBorder
import com.am.passwordtester.ui.theme.SlateBorderStrong
import com.am.passwordtester.ui.theme.TextMuted
import com.am.passwordtester.ui.theme.TextPrimary
import com.am.passwordtester.ui.theme.TextSecondary
import com.example.BuildConfig
import com.example.R

@Composable
fun SettingsAboutScreen(
    settings: AppSettings,
    onSavePasswordsChanged: (Boolean) -> Unit,
    onWipeSavedPasswords: () -> Unit,
    onTimeoutChanged: (Int) -> Unit,
    onGroupDuplicatesChanged: (Boolean) -> Unit,
    onShowHiddenChanged: (Boolean) -> Unit,
    onOpenWifiPanel: () -> Unit,
    onOpenLocationSettings: () -> Unit,
    onOpenAppSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = "Settings",
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary
            )
            Text(
                text = "Security, scanning behavior, and system controls",
                style = MaterialTheme.typography.bodySmall,
                color = CyanTelemetry
            )
        }

        // Security & Local Storage Card
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = NavySurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, SlateBorder, RoundedCornerShape(18.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Security,
                            contentDescription = null,
                            tint = EmeraldVerified,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Local Credential Security",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                    }

                    SettingsSwitchRow(
                        title = "Save password entries locally",
                        subtitle = "Encrypts the 4 password slots locally with Android Keystore AES-256-GCM. Off by default.",
                        checked = settings.savePasswordsLocally,
                        onCheckedChange = onSavePasswordsChanged,
                        testTag = "switch_save_passwords"
                    )

                    OutlinedButton(
                        onClick = onWipeSavedPasswords,
                        shape = RoundedCornerShape(12.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, CrimsonError.copy(alpha = 0.6f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonError),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("wipe_passwords_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteForever,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Wipe Saved Password Entries", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        // Scanning & Connection Timeout Card
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = NavySurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, SlateBorder, RoundedCornerShape(18.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Discovery & Connection Behavior",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )

                    Column {
                        Text(
                            text = "Connection Approval & Handshake Timeout",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(15, 25, 40).forEach { seconds ->
                                val selected = settings.connectionTimeoutSeconds == seconds
                                FilterChip(
                                    selected = selected,
                                    onClick = { onTimeoutChanged(seconds) },
                                    label = { Text("${seconds}s") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = ElectricBlue.copy(alpha = 0.25f),
                                        selectedLabelColor = CyanTelemetry,
                                        containerColor = NavySurfaceElevated,
                                        labelColor = TextSecondary
                                    )
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = SlateBorder)

                    SettingsSwitchRow(
                        title = "Group duplicate SSIDs",
                        subtitle = "Combine mesh/multi-band BSSIDs sharing the same SSID into one card showing the strongest signal.",
                        checked = settings.groupDuplicateSsids,
                        onCheckedChange = onGroupDuplicatesChanged,
                        testTag = "switch_group_duplicates"
                    )

                    HorizontalDivider(color = SlateBorder)

                    SettingsSwitchRow(
                        title = "Show hidden networks",
                        subtitle = "Include access points broadcasting empty SSIDs in scan results.",
                        checked = settings.showHiddenNetworks,
                        onCheckedChange = onShowHiddenChanged,
                        testTag = "switch_show_hidden"
                    )
                }
            }
        }

        // Android System Shortcuts
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = NavySurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, SlateBorder, RoundedCornerShape(18.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Android System Interfaces",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    SystemShortcutButton(
                        text = "Open Android Wi-Fi Panel",
                        icon = Icons.Rounded.Wifi,
                        onClick = onOpenWifiPanel
                    )
                    SystemShortcutButton(
                        text = "Open Location Settings",
                        icon = Icons.Rounded.LocationOn,
                        onClick = onOpenLocationSettings
                    )
                    SystemShortcutButton(
                        text = "Open App Permissions",
                        icon = Icons.Rounded.Settings,
                        onClick = onOpenAppSettings
                    )
                }
            }
        }

        // About AM Password Tester
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = NavySurfaceElevated,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, ElectricBlue.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            painter = painterResource(id = R.drawable.am_wifi_icon_1796414347702),
                            contentDescription = "AM Brand Emblem",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .border(1.dp, ElectricBlue, RoundedCornerShape(12.dp))
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = stringResource(R.string.about_title),
                                style = MaterialTheme.typography.titleLarge,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Developer: AM • Version ${BuildConfig.VERSION_NAME}",
                                style = MaterialTheme.typography.labelSmall,
                                color = CyanTelemetry
                            )
                        }
                    }

                    Text(
                        text = "AM Password Tester is a native Android utility built for authorized Wi-Fi discovery, single-step user-approved credential verification, and real ConnectivityManager link diagnostics.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary
                    )

                    Row(
                        verticalAlignment = Alignment.Top,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(NavySurface)
                            .border(1.dp, SlateBorder, RoundedCornerShape(12.dp))
                            .padding(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PrivacyTip,
                            contentDescription = null,
                            tint = EmeraldVerified,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "100% Offline & Private: AM Password Tester declares no INTERNET permission and works with Mobile Data and Internet turned off. All Wi-Fi scanning and password verification runs locally on-device using Android WifiManager, WifiNetworkSpecifier, and ConnectivityManager.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = TextMuted
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = TextPrimary,
                checkedTrackColor = ElectricBlue,
                uncheckedThumbColor = TextSecondary,
                uncheckedTrackColor = NavySurfaceElevated
            ),
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
private fun SystemShortcutButton(
    text: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    OutlinedButton(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, SlateBorderStrong),
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = CyanTelemetry,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = text,
            color = TextPrimary,
            style = MaterialTheme.typography.labelLarge
        )
    }
}
