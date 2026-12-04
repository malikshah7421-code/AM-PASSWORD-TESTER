package com.am.passwordtester.network

import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.LinkProperties
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.wifi.ScanResult
import android.net.wifi.WifiInfo
import android.net.wifi.WifiManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.am.passwordtester.domain.ActiveConnectionInfo
import com.am.passwordtester.domain.DiscoveredWifiNetwork
import com.am.passwordtester.permissions.PermissionManager
import com.am.passwordtester.utils.WifiFormatters
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.callbackFlow
import java.net.Inet4Address

sealed class ScanTriggerResult {
    data class Success(val updatedFromHardware: Boolean, val timestampMillis: Long) : ScanTriggerResult()
    data class Throttled(val cachedCount: Int, val message: String) : ScanTriggerResult()
    data class Blocked(val reason: String) : ScanTriggerResult()
}

class WifiScannerEngine(
    private val context: Context,
    private val permissionManager: PermissionManager
) {
    private val appContext = context.applicationContext
    private val wifiManager = appContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
    private val connectivityManager =
        appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

    private val _activeConnection = MutableStateFlow(readCurrentActiveConnection())
    val activeConnection: StateFlow<ActiveConnectionInfo> = _activeConnection.asStateFlow()

    private val _rawScanResults = MutableStateFlow<List<ScanResult>>(emptyList())
    val rawScanResults: StateFlow<List<ScanResult>> = _rawScanResults.asStateFlow()

    private val _lastScanTimestamp = MutableStateFlow<Long?>(null)
    val lastScanTimestamp: StateFlow<Long?> = _lastScanTimestamp.asStateFlow()

    private val _isThrottled = MutableStateFlow(false)
    val isThrottled: StateFlow<Boolean> = _isThrottled.asStateFlow()

    private var activeNetworkCallback: ConnectivityManager.NetworkCallback? = null
    private var scanResultsCallback: Any? = null

    fun startMonitoring() {
        registerActiveNetworkObserver()
        registerModernScanCallback()
        refreshCachedScanResults()
    }

    fun stopMonitoring() {
        activeNetworkCallback?.let { cb ->
            runCatching { connectivityManager.unregisterNetworkCallback(cb) }
        }
        activeNetworkCallback = null

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            (scanResultsCallback as? WifiManager.ScanResultsCallback)?.let { cb ->
                runCatching { wifiManager.unregisterScanResultsCallback(cb) }
            }
        }
        scanResultsCallback = null
    }

    fun observeWifiBroadcasts(): Flow<Pair<Boolean, Boolean?>> = callbackFlow {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                when (intent?.action) {
                    WifiManager.WIFI_STATE_CHANGED_ACTION -> {
                        val state = intent.getIntExtra(
                            WifiManager.EXTRA_WIFI_STATE,
                            WifiManager.WIFI_STATE_UNKNOWN
                        )
                        val enabled = state == WifiManager.WIFI_STATE_ENABLED
                        _activeConnection.value = readCurrentActiveConnection()
                        trySend(enabled to null)
                    }
                    WifiManager.SCAN_RESULTS_AVAILABLE_ACTION -> {
                        val updated = intent.getBooleanExtra(
                            WifiManager.EXTRA_RESULTS_UPDATED,
                            false
                        )
                        _isThrottled.value = !updated
                        refreshCachedScanResults()
                        _lastScanTimestamp.value = System.currentTimeMillis()
                        trySend(wifiManager.isWifiEnabled to updated)
                    }
                }
            }
        }

        val filter = IntentFilter().apply {
            addAction(WifiManager.WIFI_STATE_CHANGED_ACTION)
            addAction(WifiManager.SCAN_RESULTS_AVAILABLE_ACTION)
        }
        ContextCompat.registerReceiver(
            appContext,
            receiver,
            filter,
            ContextCompat.RECEIVER_EXPORTED
        )
        trySend(wifiManager.isWifiEnabled to null)

        awaitClose {
            runCatching { appContext.unregisterReceiver(receiver) }
        }
    }

    @SuppressLint("MissingPermission")
    fun triggerScan(): ScanTriggerResult {
        val snapshot = permissionManager.getStatusSnapshot()
        if (!snapshot.isWifiEnabled) {
            return ScanTriggerResult.Blocked("Wi-Fi is disabled. Enable Wi-Fi to scan nearby networks.")
        }
        if (!snapshot.allRequiredPermissionsGranted) {
            return ScanTriggerResult.Blocked("Required Nearby Wi-Fi / Location permissions are not granted.")
        }
        if (!snapshot.isLocationEnabled) {
            return ScanTriggerResult.Blocked("Android Location Services must be enabled to access nearby Wi-Fi scan results.")
        }

        return try {
            @Suppress("DEPRECATION")
            val started = wifiManager.startScan()
            refreshCachedScanResults()
            val now = System.currentTimeMillis()
            _lastScanTimestamp.value = now
            if (started) {
                _isThrottled.value = false
                ScanTriggerResult.Success(updatedFromHardware = true, timestampMillis = now)
            } else {
                _isThrottled.value = true
                ScanTriggerResult.Throttled(
                    cachedCount = _rawScanResults.value.size,
                    message = "Android Wi-Fi scan throttling active (4 scans per 2 min limit). Showing latest cached hardware scan results."
                )
            }
        } catch (se: SecurityException) {
            ScanTriggerResult.Blocked("Permission denied by Android system while scanning: ${se.localizedMessage}")
        } catch (e: Exception) {
            ScanTriggerResult.Blocked("Unable to initiate Wi-Fi scan: ${e.localizedMessage ?: "System error"}")
        }
    }

    @SuppressLint("MissingPermission")
    fun refreshCachedScanResults() {
        val snapshot = permissionManager.getStatusSnapshot()
        if (!snapshot.isWifiEnabled || !snapshot.allRequiredPermissionsGranted || !snapshot.isLocationEnabled) {
            if (!snapshot.isWifiEnabled) {
                _rawScanResults.value = emptyList()
            }
            _activeConnection.value = readCurrentActiveConnection()
            return
        }
        val results = runCatching { wifiManager.scanResults }.getOrDefault(emptyList())
        _rawScanResults.value = results
        _activeConnection.value = readCurrentActiveConnection()
    }

    fun buildDiscoveredNetworks(
        rawResults: List<ScanResult>,
        activeInfo: ActiveConnectionInfo,
        groupDuplicateSsids: Boolean,
        showHiddenNetworks: Boolean
    ): List<DiscoveredWifiNetwork> {
        if (!wifiManager.isWifiEnabled) return emptyList()

        val mapped = rawResults.mapNotNull { sr ->
            val rawSsid = extractSsid(sr)
            val isHidden = rawSsid.isBlank()
            if (isHidden && !showHiddenNetworks) return@mapNotNull null

            val bssid = sr.BSSID.orEmpty().ifBlank { "00:00:00:00:00:00" }
            val displaySsid = if (isHidden) "<Hidden Network>" else rawSsid
            val security = WifiFormatters.parseSecurityType(sr.capabilities)
            val level = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                wifiManager.calculateSignalLevel(sr.level)
            } else {
                WifiFormatters.rssiToSignalLevel(sr.level)
            }
            val freq = sr.frequency
            val band = WifiFormatters.frequencyToBand(freq)
            val channel = WifiFormatters.frequencyToChannel(freq)

            val isCurrent = activeInfo.isWifiConnected && (
                (!activeInfo.bssid.isNullOrBlank() && activeInfo.bssid.equals(bssid, ignoreCase = true)) ||
                    (!isHidden && !activeInfo.ssid.isNullOrBlank() && activeInfo.ssid == rawSsid)
                )

            val hotspotHint = if (isCurrent && activeInfo.isMetered) {
                "Metered / Mobile Hotspot"
            } else null

            DiscoveredWifiNetwork(
                id = "${rawSsid}|${bssid}",
                ssid = displaySsid,
                rawSsid = rawSsid,
                bssid = bssid,
                isHidden = isHidden,
                securityType = security,
                capabilitiesRaw = sr.capabilities.orEmpty(),
                rssiDbm = sr.level,
                signalLevel = level,
                frequencyMhz = freq,
                band = band,
                channelNumber = channel,
                isConnected = isCurrent,
                duplicateApCount = 1,
                hotspotHint = hotspotHint,
                lastSeenTimestamp = System.currentTimeMillis()
            )
        }

        // Deduplicate identical BSSIDs first
        val uniqueByBssid = mapped
            .groupBy { it.bssid }
            .values
            .map { group -> group.maxByOrNull { it.rssiDbm } ?: group.first() }

        val finalNetworks = if (groupDuplicateSsids) {
            val visible = uniqueByBssid.filter { !it.isHidden }
                .groupBy { it.rawSsid }
                .values
                .map { group ->
                    val strongest = group.maxByOrNull { it.rssiDbm } ?: group.first()
                    strongest.copy(
                        duplicateApCount = group.size,
                        isConnected = group.any { it.isConnected }
                    )
                }
            val hidden = uniqueByBssid.filter { it.isHidden }
            visible + hidden
        } else {
            val countsBySsid = uniqueByBssid.filter { !it.isHidden }.groupingBy { it.rawSsid }.eachCount()
            uniqueByBssid.map { net ->
                if (!net.isHidden) {
                    net.copy(duplicateApCount = countsBySsid[net.rawSsid] ?: 1)
                } else {
                    net
                }
            }
        }

        return finalNetworks.sortedWith(
            compareByDescending<DiscoveredWifiNetwork> { it.isConnected }
                .thenByDescending { it.rssiDbm }
                .thenBy { it.ssid.lowercase() }
        )
    }

    private fun extractSsid(sr: ScanResult): String {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val wifiSsid = sr.wifiSsid
            val decoded = wifiSsid?.bytes?.toString(Charsets.UTF_8)
                ?: WifiFormatters.cleanSsid(wifiSsid?.toString())
            WifiFormatters.cleanSsid(decoded)
        } else {
            @Suppress("DEPRECATION")
            WifiFormatters.cleanSsid(sr.SSID)
        }
    }

    private fun registerModernScanCallback() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && scanResultsCallback == null) {
            val cb = object : WifiManager.ScanResultsCallback() {
                override fun onScanResultsAvailable() {
                    refreshCachedScanResults()
                    _lastScanTimestamp.value = System.currentTimeMillis()
                }
            }
            scanResultsCallback = cb
            runCatching {
                wifiManager.registerScanResultsCallback(appContext.mainExecutor, cb)
            }
        }
    }

    private fun registerActiveNetworkObserver() {
        if (activeNetworkCallback != null) return
        val callback = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            object : ConnectivityManager.NetworkCallback(FLAG_INCLUDE_LOCATION_INFO) {
                override fun onAvailable(network: Network) {
                    _activeConnection.value = readCurrentActiveConnection()
                }

                override fun onCapabilitiesChanged(
                    network: Network,
                    networkCapabilities: NetworkCapabilities
                ) {
                    _activeConnection.value = parseActiveConnection(
                        networkCapabilities,
                        connectivityManager.getLinkProperties(network)
                    )
                }

                override fun onLost(network: Network) {
                    _activeConnection.value = readCurrentActiveConnection()
                }
            }
        } else {
            object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    _activeConnection.value = readCurrentActiveConnection()
                }

                override fun onCapabilitiesChanged(
                    network: Network,
                    networkCapabilities: NetworkCapabilities
                ) {
                    _activeConnection.value = parseActiveConnection(
                        networkCapabilities,
                        connectivityManager.getLinkProperties(network)
                    )
                }

                override fun onLost(network: Network) {
                    _activeConnection.value = readCurrentActiveConnection()
                }
            }
        }

        activeNetworkCallback = callback
        val request = NetworkRequest.Builder()
            .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
            .build()
        runCatching {
            connectivityManager.registerNetworkCallback(request, callback)
        }
    }

    @SuppressLint("MissingPermission")
    fun readCurrentActiveConnection(): ActiveConnectionInfo {
        val active = connectivityManager.activeNetwork
        val caps = active?.let { connectivityManager.getNetworkCapabilities(it) }
        val links = active?.let { connectivityManager.getLinkProperties(it) }
        return parseActiveConnection(caps, links)
    }

    @SuppressLint("MissingPermission")
    private fun parseActiveConnection(
        caps: NetworkCapabilities?,
        links: LinkProperties?
    ): ActiveConnectionInfo {
        val isWifi = caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true &&
            wifiManager.isWifiEnabled
        if (!isWifi) {
            return ActiveConnectionInfo(
                isWifiConnected = false,
                ssid = null,
                bssid = null,
                rssiDbm = null,
                linkSpeedMbps = null,
                frequencyMhz = null,
                ipAddress = null,
                hasInternetCapability = false,
                isValidated = false,
                isMetered = false
            )
        }

        val wifiInfo: WifiInfo? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            (caps?.transportInfo as? WifiInfo) ?: run {
                @Suppress("DEPRECATION")
                wifiManager.connectionInfo
            }
        } else {
            @Suppress("DEPRECATION")
            wifiManager.connectionInfo
        }

        val rawSsid = wifiInfo?.ssid
        val cleanedSsid = WifiFormatters.cleanSsid(rawSsid)
            .takeIf { it.isNotBlank() && it != "<unknown ssid>" }
        val bssid = wifiInfo?.bssid?.takeIf { it.isNotBlank() && it != "02:00:00:00:00:00" }
        val ip = links?.linkAddresses
            ?.mapNotNull { it.address as? Inet4Address }
            ?.firstOrNull()
            ?.hostAddress

        return ActiveConnectionInfo(
            isWifiConnected = true,
            ssid = cleanedSsid,
            bssid = bssid,
            rssiDbm = wifiInfo?.rssi?.takeIf { it > -127 },
            linkSpeedMbps = wifiInfo?.linkSpeed?.takeIf { it > 0 },
            frequencyMhz = wifiInfo?.frequency?.takeIf { it > 0 },
            ipAddress = ip,
            hasInternetCapability = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true,
            isValidated = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) == true,
            isMetered = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED) == false
        )
    }
}
