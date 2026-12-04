package com.am.passwordtester.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Router
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WifiFind
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.am.passwordtester.domain.ConnectionVerificationResult
import com.am.passwordtester.domain.DiscoveredWifiNetwork
import com.am.passwordtester.domain.TestingState
import com.am.passwordtester.ui.components.InfoChip
import com.am.passwordtester.ui.components.PasswordSlotField
import com.am.passwordtester.ui.components.SignalStrengthIndicator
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
import com.am.passwordtester.ui.theme.ObsidianBlack
import com.am.passwordtester.ui.theme.SlateBorder
import com.am.passwordtester.ui.theme.SlateBorderStrong
import com.am.passwordtester.ui.theme.TextMuted
import com.am.passwordtester.ui.theme.TextPrimary
import com.am.passwordtester.ui.theme.TextSecondary
import com.am.passwordtester.viewmodel.MainUiState
import com.example.R

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TestingScreen(
    uiState: MainUiState,
    onSelectNetworkFromDashboard: () -> Unit,
    onPasswordChange: (Int, String) -> Unit,
    onClearPassword: (Int) -> Unit,
    onStartTest: () -> Unit,
    onRetryCurrent: () -> Unit,
    onTryNext: () -> Unit,
    onCancelTest: () -> Unit,
    onDisconnectSession: () -> Unit,
    onSuggestNetwork: () -> Unit,
    modifier: Modifier = Modifier
) {
    val selectedNetwork = uiState.selectedNetwork

    if (selectedNetwork == null) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = NavySurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, SlateBorder, RoundedCornerShape(20.dp))
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WifiFind,
                        contentDescription = null,
                        tint = CyanTelemetry,
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "No Network Selected",
                        style = MaterialTheme.typography.headlineSmall,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Select an authorized Wi-Fi router or mobile hotspot from the Dashboard to inspect its parameters and run single-step connection verification.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    Spacer(modifier = Modifier.height(18.dp))
                    Button(
                        onClick = onSelectNetworkFromDashboard,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ElectricBlue,
                            contentColor = TextPrimary
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("go_to_dashboard_button")
                    ) {
                        Text("Browse Nearby Networks", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
        return
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Selected Network Summary Card
        item {
            SelectedNetworkCard(network = selectedNetwork)
        }

        // Testing Status & Progress Panel
        item {
            TestingStatusCard(
                uiState = uiState,
                onCancelTest = onCancelTest
            )
        }

        // Connection Verification Result Card
        item {
            AnimatedVisibility(visible = uiState.verificationResult != null) {
                uiState.verificationResult?.let { result ->
                    ConnectionResultCard(
                        result = result,
                        suggestionMessage = uiState.suggestionMessage,
                        onDisconnectSession = onDisconnectSession,
                        onSuggestNetwork = onSuggestNetwork
                    )
                }
            }
        }

        // All 4 Slots Completed Card
        item {
            AnimatedVisibility(visible = uiState.allTestsCompleted && uiState.testingState != TestingState.CONNECTED) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = AmberSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, AmberWarning.copy(alpha = 0.6f), RoundedCornerShape(18.dp))
                        .testTag("all_tests_completed_card")
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = stringResource(R.string.status_all_tests_completed),
                            style = MaterialTheme.typography.titleMedium,
                            color = AmberWarning,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = stringResource(R.string.status_all_tests_completed_desc),
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPrimary
                        )
                    }
                }
            }
        }

        // Four Password Slots Section
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Authorized Passwords (4 Slots)",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    Text(
                        text = if (uiState.settings.savePasswordsLocally) {
                            "Encrypted local storage enabled (Android Keystore)"
                        } else {
                            "Memory-only mode • Never logged or transmitted"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.VerifiedUser,
                    contentDescription = "Local security active",
                    tint = EmeraldVerified,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        items(4) { index ->
            val slot = uiState.passwordSlots[index]
            PasswordSlotField(
                slot = slot,
                isActiveSlot = index == uiState.activeSlotIndex,
                enabled = !uiState.isTestInProgress,
                onValueChange = { onPasswordChange(index, it) },
                onClear = { onClearPassword(index) }
            )
        }

        // Testing Control Buttons (User-Controlled Only)
        item {
            TestingControlsPanel(
                uiState = uiState,
                supportsPasswordTesting = selectedNetwork.securityType.supportsPasswordTest && !selectedNetwork.isHidden,
                onStartTest = onStartTest,
                onRetryCurrent = onRetryCurrent,
                onTryNext = onTryNext
            )
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SelectedNetworkCard(network: DiscoveredWifiNetwork) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = NavySurfaceElevated,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.5.dp, ElectricBlue.copy(alpha = 0.7f), RoundedCornerShape(18.dp))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.selected_network_title),
                    style = MaterialTheme.typography.labelSmall,
                    color = CyanTelemetry
                )
                SignalStrengthIndicator(
                    signalLevel = network.signalLevel,
                    rssiDbm = network.rssiDbm
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Router,
                    contentDescription = null,
                    tint = ElectricBlue,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = network.ssid,
                    style = MaterialTheme.typography.headlineSmall,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "BSSID ${network.bssid}",
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted
            )
            Spacer(modifier = Modifier.height(10.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                InfoChip(
                    text = network.securityType.displayLabel,
                    icon = Icons.Rounded.Lock,
                    tint = CyanTelemetry
                )
                InfoChip(
                    text = "${network.band.displayLabel} • Ch ${network.channelNumber}",
                    tint = TextSecondary
                )
                InfoChip(
                    text = "${network.rssiDbm} dBm",
                    tint = TextSecondary
                )
            }

            if (!network.securityType.supportsPasswordTest || network.isHidden) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = if (network.isHidden) {
                        "Hidden networks without a visible SSID cannot be tested via Android WifiNetworkSpecifier."
                    } else {
                        "${network.securityType.displayLabel} networks do not support WPA passphrase testing via WifiNetworkSpecifier."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = AmberWarning
                )
            }
        }
    }
}

@Composable
private fun TestingStatusCard(
    uiState: MainUiState,
    onCancelTest: () -> Unit
) {
    val state = uiState.testingState
    val statusColor = when (state) {
        TestingState.CONNECTED -> EmeraldVerified
        TestingState.FAILED -> CrimsonError
        TestingState.CANCELLED, TestingState.WAITING_FOR_USER_APPROVAL -> AmberWarning
        TestingState.CONNECTING, TestingState.VERIFYING_CONNECTION, TestingState.SCANNING -> CyanTelemetry
        TestingState.READY, TestingState.NETWORK_SELECTED -> ElectricBlue
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = NavySurface,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, statusColor.copy(alpha = 0.55f), RoundedCornerShape(18.dp))
            .testTag("testing_status_card")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Testing Status",
                    style = MaterialTheme.typography.titleSmall,
                    color = TextSecondary
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(statusColor.copy(alpha = 0.18f))
                        .border(1.dp, statusColor.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = state.badgeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = statusColor,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = when {
                    uiState.isTestInProgress -> "Testing Password ${uiState.currentSlotNumber} of 4"
                    state == TestingState.CONNECTED -> "Password ${uiState.currentSlotNumber} of 4: Verified Connected"
                    state == TestingState.FAILED -> "Password ${uiState.currentSlotNumber}: Failed"
                    state == TestingState.CANCELLED -> "Password ${uiState.currentSlotNumber}: Cancelled by user"
                    else -> "Active Slot: Password ${uiState.currentSlotNumber} of 4"
                },
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                fontWeight = FontWeight.SemiBold
            )

            if (uiState.isTestInProgress) {
                Spacer(modifier = Modifier.height(10.dp))
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = statusColor,
                    trackColor = NavySurfaceElevated
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = when (state) {
                        TestingState.WAITING_FOR_USER_APPROVAL ->
                            "Approve the Android system Wi-Fi connection dialog to proceed."
                        TestingState.CONNECTING ->
                            "Associating with access point..."
                        TestingState.VERIFYING_CONNECTION ->
                            "Verifying real ConnectivityManager & link state..."
                        else -> "Processing..."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onCancelTest,
                    shape = RoundedCornerShape(12.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, CrimsonError.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("cancel_test_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Cancel,
                        contentDescription = null,
                        tint = CrimsonError,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.action_cancel_test),
                        color = CrimsonError,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
private fun ConnectionResultCard(
    result: ConnectionVerificationResult,
    suggestionMessage: String?,
    onDisconnectSession: () -> Unit,
    onSuggestNetwork: () -> Unit
) {
    val accent = if (result.isSuccess) EmeraldVerified else CrimsonError
    val bg = if (result.isSuccess) EmeraldSurface else CrimsonSurface

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = bg,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, accent.copy(alpha = 0.65f), RoundedCornerShape(18.dp))
            .testTag("connection_result_card")
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (result.isSuccess) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = if (result.isSuccess) {
                        stringResource(R.string.status_connection_successful)
                    } else {
                        stringResource(R.string.status_connection_failed)
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = accent,
                    fontWeight = FontWeight.Bold
                )
            }

            if (result.isSuccess) {
                ResultDetailRow("Connected SSID", result.connectedSsid ?: "Unknown")
                ResultDetailRow("Connection Status", result.actualConnectionStatus)
                ResultDetailRow("Connection Type", result.transportType)
                ResultDetailRow(
                    "Local Wi-Fi Link",
                    if (result.localConnectivityVerified) "Verified (Offline Handshake OK)" else "Unverified"
                )
                ResultDetailRow(
                    "Internet Required",
                    "No • 100% Offline (${if (result.hasInternetAccess && result.isValidated) "WAN also reachable" else "Local link only"})"
                )
                result.ipAddress?.let { ResultDetailRow("Assigned IP", it) }
                result.linkSpeedMbps?.let { ResultDetailRow("Link Speed", "$it Mbps") }
                Text(
                    text = result.diagnosticMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )

                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onDisconnectSession,
                        shape = RoundedCornerShape(12.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, TextSecondary.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("disconnect_session_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LinkOff,
                            contentDescription = null,
                            tint = TextPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Disconnect", color = TextPrimary, style = MaterialTheme.typography.labelMedium)
                    }
                    Button(
                        onClick = onSuggestNetwork,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldVerified,
                            contentColor = ObsidianBlack
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("suggest_network_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.BookmarkAdd,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Save to Android", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    }
                }

                if (!suggestionMessage.isNullOrBlank()) {
                    Text(
                        text = suggestionMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = CyanTelemetry
                    )
                }
            } else {
                result.errorCategory?.let { category ->
                    ResultDetailRow("Error Category", category.displayTitle)
                }
                ResultDetailRow("Status", result.actualConnectionStatus)
                Text(
                    text = result.diagnosticMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextPrimary
                )
            }
        }
    }
}

@Composable
private fun ResultDetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.labelSmall,
            color = TextPrimary
        )
    }
}

@Composable
private fun TestingControlsPanel(
    uiState: MainUiState,
    supportsPasswordTesting: Boolean,
    onStartTest: () -> Unit,
    onRetryCurrent: () -> Unit,
    onTryNext: () -> Unit
) {
    val showFailureActions = uiState.testingState == TestingState.FAILED ||
        uiState.testingState == TestingState.CANCELLED

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Button(
            onClick = onStartTest,
            enabled = supportsPasswordTesting && !uiState.isTestInProgress,
            colors = ButtonDefaults.buttonColors(
                containerColor = ElectricBlue,
                contentColor = TextPrimary
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("start_test_button")
        ) {
            Icon(
                imageVector = Icons.Rounded.PlayArrow,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.action_start_test),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold
            )
        }

        if (showFailureActions) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onRetryCurrent,
                    enabled = supportsPasswordTesting && !uiState.isTestInProgress,
                    shape = RoundedCornerShape(14.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, CyanTelemetry.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("retry_current_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        tint = CyanTelemetry,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.action_retry_current),
                        color = CyanTelemetry,
                        style = MaterialTheme.typography.labelMedium
                    )
                }

                Button(
                    onClick = onTryNext,
                    enabled = supportsPasswordTesting &&
                        !uiState.isTestInProgress &&
                        !uiState.allTestsCompleted,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NavySurfaceElevated,
                        contentColor = TextPrimary
                    ),
                    shape = RoundedCornerShape(14.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, SlateBorderStrong),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("try_next_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = null,
                        tint = ElectricBlue,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.action_try_next),
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }
    }
}
