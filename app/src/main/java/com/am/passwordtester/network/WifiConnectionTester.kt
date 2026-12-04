package com.am.passwordtester.network

import android.annotation.SuppressLint
import android.content.Context
import android.net.ConnectivityManager
import android.net.LinkProperties
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.wifi.WifiInfo
import android.net.wifi.WifiManager
import android.net.wifi.WifiNetworkSpecifier
import android.net.wifi.WifiNetworkSuggestion
import android.os.Build
import com.am.passwordtester.domain.ConnectionErrorCategory
import com.am.passwordtester.domain.ConnectionVerificationResult
import com.am.passwordtester.domain.DiscoveredWifiNetwork
import com.am.passwordtester.domain.TestingState
import com.am.passwordtester.domain.WifiSecurityType
import com.am.passwordtester.permissions.PermissionManager
import com.am.passwordtester.utils.WifiFormatters
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.net.Inet4Address
import java.util.concurrent.atomic.AtomicBoolean

class WifiConnectionTester(
    context: Context,
    private val permissionManager: PermissionManager
) {
    private val appContext = context.applicationContext
    private val connectivityManager =
        appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    private val wifiManager =
        appContext.getSystemService(Context.WIFI_SERVICE) as WifiManager

    private val _liveState = MutableStateFlow(TestingState.READY)
    val liveState: StateFlow<TestingState> = _liveState.asStateFlow()

    private var activeCallback: ConnectivityManager.NetworkCallback? = null
    private val userCancelledFlag = AtomicBoolean(false)
    private var activeDeferred: CompletableDeferred<ConnectionVerificationResult>? = null

    fun releaseActiveConnection() {
        activeCallback?.let { cb ->
            runCatching { connectivityManager.unregisterNetworkCallback(cb) }
        }
        activeCallback = null
    }

    fun cancelCurrentAttempt() {
        userCancelledFlag.set(true)
        releaseActiveConnection()
        activeDeferred?.let { deferred ->
            if (!deferred.isCompleted) {
                deferred.complete(
                    ConnectionVerificationResult(
                        isSuccess = false,
                        connectedSsid = null,
                        bssid = null,
                        actualConnectionStatus = "Cancelled by user",
                        transportType = "Wi-Fi",
                        localConnectivityVerified = false,
                        hasInternetAccess = false,
                        isValidated = false,
                        isMetered = false,
                        linkSpeedMbps = null,
                        frequencyMhz = null,
                        ipAddress = null,
                        errorCategory = ConnectionErrorCategory.USER_CANCELLED,
                        diagnosticMessage = "Connection test was cancelled by the user before verification completed."
                    )
                )
            }
        }
        _liveState.value = TestingState.CANCELLED
    }

    @SuppressLint("MissingPermission")
    suspend fun testSinglePassword(
        network: DiscoveredWifiNetwork,
        password: String,
        timeoutSeconds: Int,
        onStateChanged: (TestingState) -> Unit
    ): ConnectionVerificationResult = withContext(Dispatchers.Main) {
        releaseActiveConnection()
        userCancelledFlag.set(false)

        val permSnapshot = permissionManager.getStatusSnapshot()
        if (!permSnapshot.isWifiEnabled) {
            return@withContext failureResult(
                category = ConnectionErrorCategory.NETWORK_UNAVAILABLE,
                status = "Wi-Fi disabled",
                diagnostic = "Wi-Fi hardware radio is turned off. Enable Wi-Fi and try again."
            )
        }
        if (!permSnapshot.allRequiredPermissionsGranted) {
            return@withContext failureResult(
                category = ConnectionErrorCategory.PERMISSION_DENIED,
                status = "Permission denied",
                diagnostic = "Required Nearby Wi-Fi / Location permissions were not granted."
            )
        }
        if (network.isHidden || network.rawSsid.isBlank()) {
            return@withContext failureResult(
                category = ConnectionErrorCategory.UNSUPPORTED_CONFIGURATION,
                status = "Hidden SSID unsupported",
                diagnostic = "Android WifiNetworkSpecifier requires a visible SSID name to initiate an authorized connection prompt."
            )
        }
        val validationError = WifiFormatters.validateWpaPassword(password, network.securityType)
        if (validationError != null) {
            return@withContext failureResult(
                category = ConnectionErrorCategory.UNSUPPORTED_CONFIGURATION,
                status = "Invalid configuration or passphrase",
                diagnostic = validationError
            )
        }

        val specifier = try {
            val builder = WifiNetworkSpecifier.Builder()
                .setSsid(network.rawSsid)
            when (network.securityType) {
                WifiSecurityType.WPA3_SAE -> builder.setWpa3Passphrase(password)
                WifiSecurityType.WPA2_PSK,
                WifiSecurityType.WPA_PSK,
                WifiSecurityType.WPA2_WPA3_TRANSITION -> builder.setWpa2Passphrase(password)
                else -> {
                    return@withContext failureResult(
                        category = ConnectionErrorCategory.UNSUPPORTED_CONFIGURATION,
                        status = "Unsupported security protocol",
                        diagnostic = "${network.securityType.displayLabel} cannot be tested with WifiNetworkSpecifier."
                    )
                }
            }
            builder.build()
        } catch (e: IllegalArgumentException) {
            return@withContext failureResult(
                category = ConnectionErrorCategory.UNSUPPORTED_CONFIGURATION,
                status = "Invalid specifier",
                diagnostic = e.localizedMessage ?: "The passphrase or network configuration is invalid."
            )
        }

        val request = NetworkRequest.Builder()
            .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
            .removeCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .setNetworkSpecifier(specifier)
            .build()

        val deferred = CompletableDeferred<ConnectionVerificationResult>()
        activeDeferred = deferred
        val startElapsedMs = System.currentTimeMillis()
        val timeoutMs = timeoutSeconds.coerceIn(10, 60) * 1000L

        val callback = createNetworkCallback(
            targetNetwork = network,
            startElapsedMs = startElapsedMs,
            timeoutMs = timeoutMs,
            deferred = deferred,
            onStateChanged = onStateChanged
        )
        activeCallback = callback

        try {
            _liveState.value = TestingState.WAITING_FOR_USER_APPROVAL
            onStateChanged(TestingState.WAITING_FOR_USER_APPROVAL)
            connectivityManager.requestNetwork(request, callback, timeoutMs.toInt())
        } catch (se: SecurityException) {
            releaseActiveConnection()
            return@withContext failureResult(
                category = ConnectionErrorCategory.PERMISSION_DENIED,
                status = "SecurityException",
                diagnostic = "Android denied requestNetwork(): ${se.localizedMessage ?: "Missing CHANGE_NETWORK_STATE or Wi-Fi permissions."}"
            )
        } catch (e: Exception) {
            releaseActiveConnection()
            return@withContext failureResult(
                category = ConnectionErrorCategory.SYSTEM_ERROR,
                status = "Request failed",
                diagnostic = e.localizedMessage ?: "Failed to initiate Android Wi-Fi connection request."
            )
        }

        val result = deferred.await()
        activeDeferred = null
        result
    }

    private fun createNetworkCallback(
        targetNetwork: DiscoveredWifiNetwork,
        startElapsedMs: Long,
        timeoutMs: Long,
        deferred: CompletableDeferred<ConnectionVerificationResult>,
        onStateChanged: (TestingState) -> Unit
    ): ConnectivityManager.NetworkCallback {
        var latestCaps: NetworkCapabilities? = null
        var latestLinks: LinkProperties? = null
        var verificationScheduled = false
        val mainHandler = android.os.Handler(android.os.Looper.getMainLooper())

        fun verifyNetwork(androidNetwork: Network): ConnectionVerificationResult {
            val caps = latestCaps ?: connectivityManager.getNetworkCapabilities(androidNetwork)
            val links = latestLinks ?: connectivityManager.getLinkProperties(androidNetwork)

            val hasWifiTransport = caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
            if (!hasWifiTransport) {
                return failureResult(
                    category = ConnectionErrorCategory.SYSTEM_ERROR,
                    status = "Transport mismatch",
                    diagnostic = "Android returned an active network without Wi-Fi transport capability."
                )
            }

            val wifiInfo = extractWifiInfo(caps)
            val actualSsid = WifiFormatters.cleanSsid(wifiInfo?.ssid)
                .takeIf { it.isNotBlank() && it != "<unknown ssid>" }
                ?: targetNetwork.rawSsid
            val actualBssid = wifiInfo?.bssid?.takeIf { it.isNotBlank() && it != "02:00:00:00:00:00" }
                ?: targetNetwork.bssid
            val ipv4 = links?.linkAddresses
                ?.mapNotNull { it.address as? Inet4Address }
                ?.firstOrNull()
                ?.hostAddress

            val hasInternetCap = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
            val isValidated = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) == true
            val isMetered = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED) == false
            val linkSpeed = wifiInfo?.linkSpeed?.takeIf { it > 0 }
            val freq = wifiInfo?.frequency?.takeIf { it > 0 } ?: targetNetwork.frequencyMhz

            val localVerified = hasWifiTransport && (links != null || wifiInfo != null)
            if (!localVerified) {
                return failureResult(
                    category = ConnectionErrorCategory.NETWORK_UNAVAILABLE,
                    status = "Link verification failed",
                    diagnostic = "Android could not verify local Wi-Fi link properties on the interface."
                )
            }

            val internetSummary = when {
                isValidated -> "Local Wi-Fi link verified (Offline check passed • Router also reports WAN internet)"
                hasInternetCap -> "Local Wi-Fi link verified (Offline check passed • No internet connection required)"
                else -> "Local Wi-Fi association & password verified offline via WifiNetworkSpecifier"
            }

            return ConnectionVerificationResult(
                isSuccess = true,
                connectedSsid = actualSsid,
                bssid = actualBssid,
                actualConnectionStatus = "Associated & Verified via ConnectivityManager",
                transportType = "Wi-Fi (${WifiFormatters.frequencyToBand(freq).displayLabel})",
                localConnectivityVerified = true,
                hasInternetAccess = hasInternetCap && isValidated,
                isValidated = isValidated,
                isMetered = isMetered,
                linkSpeedMbps = linkSpeed,
                frequencyMhz = freq,
                ipAddress = ipv4,
                errorCategory = null,
                diagnosticMessage = internetSummary
            )
        }

        val baseCallback = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            object : ConnectivityManager.NetworkCallback(FLAG_INCLUDE_LOCATION_INFO) {
                override fun onAvailable(network: Network) {
                    if (userCancelledFlag.get() || deferred.isCompleted) return
                    _liveState.value = TestingState.CONNECTING
                    onStateChanged(TestingState.CONNECTING)
                    latestCaps = connectivityManager.getNetworkCapabilities(network)
                    latestLinks = connectivityManager.getLinkProperties(network)

                    if (!verificationScheduled) {
                        verificationScheduled = true
                        _liveState.value = TestingState.VERIFYING_CONNECTION
                        onStateChanged(TestingState.VERIFYING_CONNECTION)
                        mainHandler.postDelayed({
                            if (!deferred.isCompleted && !userCancelledFlag.get()) {
                                val verified = verifyNetwork(network)
                                _liveState.value = if (verified.isSuccess) TestingState.CONNECTED else TestingState.FAILED
                                onStateChanged(_liveState.value)
                                deferred.complete(verified)
                            }
                        }, 650L)
                    }
                }

                override fun onCapabilitiesChanged(
                    network: Network,
                    networkCapabilities: NetworkCapabilities
                ) {
                    latestCaps = networkCapabilities
                    if (!deferred.isCompleted && !userCancelledFlag.get()) {
                        val verified = verifyNetwork(network)
                        if (verified.isSuccess) {
                            _liveState.value = TestingState.CONNECTED
                            onStateChanged(TestingState.CONNECTED)
                            deferred.complete(verified)
                        }
                    }
                }

                override fun onLinkPropertiesChanged(
                    network: Network,
                    linkProperties: LinkProperties
                ) {
                    latestLinks = linkProperties
                    if (!deferred.isCompleted && !userCancelledFlag.get() && latestCaps != null) {
                        val verified = verifyNetwork(network)
                        if (verified.isSuccess) {
                            _liveState.value = TestingState.CONNECTED
                            onStateChanged(TestingState.CONNECTED)
                            deferred.complete(verified)
                        }
                    }
                }

                override fun onUnavailable() {
                    handleUnavailable(
                        startElapsedMs = startElapsedMs,
                        timeoutMs = timeoutMs,
                        deferred = deferred,
                        onStateChanged = onStateChanged
                    )
                }

                override fun onLost(network: Network) {
                    if (!deferred.isCompleted && !userCancelledFlag.get()) {
                        _liveState.value = TestingState.FAILED
                        onStateChanged(TestingState.FAILED)
                        deferred.complete(
                            failureResult(
                                category = ConnectionErrorCategory.NETWORK_UNAVAILABLE,
                                status = "Connection lost",
                                diagnostic = "Wi-Fi link dropped during verification before stability was confirmed."
                            )
                        )
                    }
                }
            }
        } else {
            object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    if (userCancelledFlag.get() || deferred.isCompleted) return
                    _liveState.value = TestingState.VERIFYING_CONNECTION
                    onStateChanged(TestingState.VERIFYING_CONNECTION)
                    latestCaps = connectivityManager.getNetworkCapabilities(network)
                    latestLinks = connectivityManager.getLinkProperties(network)
                    val verified = verifyNetwork(network)
                    if (verified.isSuccess) {
                        _liveState.value = TestingState.CONNECTED
                        onStateChanged(TestingState.CONNECTED)
                    } else {
                        _liveState.value = TestingState.FAILED
                        onStateChanged(TestingState.FAILED)
                    }
                    deferred.complete(verified)
                }

                override fun onCapabilitiesChanged(
                    network: Network,
                    networkCapabilities: NetworkCapabilities
                ) {
                    latestCaps = networkCapabilities
                }

                override fun onLinkPropertiesChanged(
                    network: Network,
                    linkProperties: LinkProperties
                ) {
                    latestLinks = linkProperties
                }

                override fun onUnavailable() {
                    handleUnavailable(
                        startElapsedMs = startElapsedMs,
                        timeoutMs = timeoutMs,
                        deferred = deferred,
                        onStateChanged = onStateChanged
                    )
                }

                override fun onLost(network: Network) {
                    if (!deferred.isCompleted && !userCancelledFlag.get()) {
                        _liveState.value = TestingState.FAILED
                        onStateChanged(TestingState.FAILED)
                        deferred.complete(
                            failureResult(
                                category = ConnectionErrorCategory.NETWORK_UNAVAILABLE,
                                status = "Connection lost",
                                diagnostic = "Wi-Fi connection was lost during handshake verification."
                            )
                        )
                    }
                }
            }
        }

        return baseCallback
    }

    private fun handleUnavailable(
        startElapsedMs: Long,
        timeoutMs: Long,
        deferred: CompletableDeferred<ConnectionVerificationResult>,
        onStateChanged: (TestingState) -> Unit
    ) {
        if (deferred.isCompleted) return
        val elapsed = System.currentTimeMillis() - startElapsedMs
        val wifiEnabled = wifiManager.isWifiEnabled

        val result = when {
            userCancelledFlag.get() -> {
                _liveState.value = TestingState.CANCELLED
                onStateChanged(TestingState.CANCELLED)
                failureResult(
                    category = ConnectionErrorCategory.USER_CANCELLED,
                    status = "Cancelled",
                    diagnostic = "Connection attempt was cancelled."
                )
            }
            !wifiEnabled -> {
                _liveState.value = TestingState.FAILED
                onStateChanged(TestingState.FAILED)
                failureResult(
                    category = ConnectionErrorCategory.NETWORK_UNAVAILABLE,
                    status = "Wi-Fi disabled",
                    diagnostic = "Wi-Fi was turned off before the connection could complete."
                )
            }
            elapsed >= timeoutMs - 1500L -> {
                _liveState.value = TestingState.FAILED
                onStateChanged(TestingState.FAILED)
                failureResult(
                    category = ConnectionErrorCategory.CONNECTION_TIMEOUT,
                    status = "Connection timed out",
                    diagnostic = "Timed out after ${timeoutMs / 1000}s waiting for user approval or router association."
                )
            }
            else -> {
                _liveState.value = TestingState.FAILED
                onStateChanged(TestingState.FAILED)
                failureResult(
                    category = ConnectionErrorCategory.AUTHENTICATION_FAILURE,
                    status = "Authentication failed or cancelled",
                    diagnostic = "Android reported onUnavailable(). Either the router rejected the passphrase, the network went out of range, or the system approval dialog was dismissed."
                )
            }
        }
        releaseActiveConnection()
        deferred.complete(result)
    }

    @SuppressLint("MissingPermission")
    private fun extractWifiInfo(caps: NetworkCapabilities?): WifiInfo? {
        val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            caps?.transportInfo as? WifiInfo
        } else null
        return info ?: run {
            @Suppress("DEPRECATION")
            wifiManager.connectionInfo
        }
    }

    @SuppressLint("MissingPermission")
    fun suggestVerifiedNetwork(network: DiscoveredWifiNetwork, password: String): Pair<Boolean, String> {
        if (network.rawSsid.isBlank()) {
            return false to "Cannot suggest a hidden network without a valid SSID."
        }
        return try {
            val builder = WifiNetworkSuggestion.Builder()
                .setSsid(network.rawSsid)
            when (network.securityType) {
                WifiSecurityType.WPA3_SAE -> builder.setWpa3Passphrase(password)
                WifiSecurityType.WPA2_PSK,
                WifiSecurityType.WPA_PSK,
                WifiSecurityType.WPA2_WPA3_TRANSITION -> builder.setWpa2Passphrase(password)
                else -> return false to "Network security type is not eligible for WPA suggestion."
            }
            val status = wifiManager.addNetworkSuggestions(listOf(builder.build()))
            if (status == WifiManager.STATUS_NETWORK_SUGGESTIONS_SUCCESS) {
                true to "Suggested '${network.ssid}' to Android Wi-Fi manager for system-level connectivity."
            } else {
                false to "Android Wi-Fi suggestion returned status code $status."
            }
        } catch (e: Exception) {
            false to (e.localizedMessage ?: "Failed to add Wi-Fi suggestion.")
        }
    }

    private fun failureResult(
        category: ConnectionErrorCategory,
        status: String,
        diagnostic: String
    ): ConnectionVerificationResult {
        return ConnectionVerificationResult(
            isSuccess = false,
            connectedSsid = null,
            bssid = null,
            actualConnectionStatus = status,
            transportType = "Wi-Fi",
            localConnectivityVerified = false,
            hasInternetAccess = false,
            isValidated = false,
            isMetered = false,
            linkSpeedMbps = null,
            frequencyMhz = null,
            ipAddress = null,
            errorCategory = category,
            diagnosticMessage = diagnostic
        )
    }
}
