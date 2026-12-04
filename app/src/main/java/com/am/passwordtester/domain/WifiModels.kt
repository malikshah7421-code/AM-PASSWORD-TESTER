package com.am.passwordtester.domain

enum class WifiSecurityType(
    val displayLabel: String,
    val supportsPasswordTest: Boolean,
    val isEncrypted: Boolean
) {
    WPA3_SAE("WPA3-SAE", true, true),
    WPA2_WPA3_TRANSITION("WPA2/WPA3", true, true),
    WPA2_PSK("WPA2-PSK", true, true),
    WPA_PSK("WPA-PSK", true, true),
    WEP("WEP (Legacy)", false, true),
    WPA_EAP("WPA-Enterprise", false, true),
    OWE("OWE (Enhanced Open)", false, true),
    OPEN("Open (No Password)", false, false),
    UNKNOWN("Unknown Security", false, true)
}

enum class NetworkBand(val displayLabel: String) {
    BAND_2_4_GHZ("2.4 GHz"),
    BAND_5_GHZ("5 GHz"),
    BAND_6_GHZ("6 GHz"),
    UNKNOWN("Unknown")
}

enum class NetworkFilter(val label: String) {
    ALL("All"),
    SECURED("Secured"),
    BAND_5_GHZ("5 GHz"),
    BAND_2_4_GHZ("2.4 GHz")
}

data class DiscoveredWifiNetwork(
    val id: String,
    val ssid: String,
    val rawSsid: String,
    val bssid: String,
    val isHidden: Boolean,
    val securityType: WifiSecurityType,
    val capabilitiesRaw: String,
    val rssiDbm: Int,
    val signalLevel: Int,
    val frequencyMhz: Int,
    val band: NetworkBand,
    val channelNumber: Int,
    val isConnected: Boolean,
    val duplicateApCount: Int = 1,
    val hotspotHint: String? = null,
    val lastSeenTimestamp: Long = System.currentTimeMillis()
)

enum class TestingState(val badgeLabel: String) {
    READY("READY"),
    SCANNING("SCANNING"),
    NETWORK_SELECTED("NETWORK SELECTED"),
    WAITING_FOR_USER_APPROVAL("WAITING FOR USER APPROVAL"),
    CONNECTING("CONNECTING"),
    VERIFYING_CONNECTION("VERIFYING CONNECTION"),
    CONNECTED("CONNECTED"),
    FAILED("FAILED"),
    CANCELLED("CANCELLED")
}

enum class SlotTestStatus {
    UNTESTED,
    ACTIVE,
    FAILED,
    SUCCEEDED
}

data class PasswordSlotState(
    val slotNumber: Int,
    val value: String = "",
    val status: SlotTestStatus = SlotTestStatus.UNTESTED,
    val errorMessage: String? = null
)

enum class ConnectionErrorCategory(val displayTitle: String) {
    AUTHENTICATION_FAILURE("Authentication Failure"),
    USER_CANCELLED("User Cancellation"),
    NETWORK_UNAVAILABLE("Network Unavailable"),
    PERMISSION_DENIED("Permission Denied"),
    CONNECTION_TIMEOUT("Connection Timeout"),
    UNSUPPORTED_CONFIGURATION("Unsupported Network Configuration"),
    SYSTEM_ERROR("Other System Error")
}

data class ConnectionVerificationResult(
    val isSuccess: Boolean,
    val connectedSsid: String?,
    val bssid: String?,
    val actualConnectionStatus: String,
    val transportType: String,
    val localConnectivityVerified: Boolean,
    val hasInternetAccess: Boolean,
    val isValidated: Boolean,
    val isMetered: Boolean,
    val linkSpeedMbps: Int?,
    val frequencyMhz: Int?,
    val ipAddress: String?,
    val errorCategory: ConnectionErrorCategory? = null,
    val diagnosticMessage: String,
    val verifiedAtMillis: Long = System.currentTimeMillis()
)

data class ActiveConnectionInfo(
    val isWifiConnected: Boolean,
    val ssid: String?,
    val bssid: String?,
    val rssiDbm: Int?,
    val linkSpeedMbps: Int?,
    val frequencyMhz: Int?,
    val ipAddress: String?,
    val hasInternetCapability: Boolean,
    val isValidated: Boolean,
    val isMetered: Boolean
)

data class TestHistoryEntry(
    val id: String,
    val ssid: String,
    val bssid: String,
    val passwordSlotNumber: Int,
    val timestampMillis: Long,
    val resultLabel: String,
    val isSuccess: Boolean,
    val errorCategory: ConnectionErrorCategory?,
    val diagnosticSummary: String,
    val hasInternetAccess: Boolean
)

data class AppSettings(
    val savePasswordsLocally: Boolean = false,
    val connectionTimeoutSeconds: Int = 25,
    val groupDuplicateSsids: Boolean = false,
    val showHiddenNetworks: Boolean = true
)

data class PermissionStatusSnapshot(
    val allRequiredPermissionsGranted: Boolean,
    val missingPermissions: List<String>,
    val isPermanentlyDenied: Boolean,
    val isLocationEnabled: Boolean,
    val isWifiEnabled: Boolean
)
