package com.am.passwordtester.viewmodel

import android.app.Activity
import android.app.Application
import android.net.wifi.ScanResult
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.am.passwordtester.data.PreferencesRepository
import com.am.passwordtester.domain.ActiveConnectionInfo
import com.am.passwordtester.domain.AppSettings
import com.am.passwordtester.domain.ConnectionErrorCategory
import com.am.passwordtester.domain.ConnectionVerificationResult
import com.am.passwordtester.domain.DiscoveredWifiNetwork
import com.am.passwordtester.domain.NetworkBand
import com.am.passwordtester.domain.NetworkFilter
import com.am.passwordtester.domain.PasswordSlotState
import com.am.passwordtester.domain.PermissionStatusSnapshot
import com.am.passwordtester.domain.SlotTestStatus
import com.am.passwordtester.domain.TestHistoryEntry
import com.am.passwordtester.domain.TestingState
import com.am.passwordtester.network.ScanTriggerResult
import com.am.passwordtester.network.WifiConnectionTester
import com.am.passwordtester.network.WifiScannerEngine
import com.am.passwordtester.permissions.PermissionManager
import com.am.passwordtester.utils.WifiFormatters
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class MainUiState(
    val permissionSnapshot: PermissionStatusSnapshot = PermissionStatusSnapshot(
        allRequiredPermissionsGranted = false,
        missingPermissions = emptyList(),
        isPermanentlyDenied = false,
        isLocationEnabled = false,
        isWifiEnabled = false
    ),
    val activeConnection: ActiveConnectionInfo = ActiveConnectionInfo(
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
    ),
    val allDiscoveredNetworks: List<DiscoveredWifiNetwork> = emptyList(),
    val filteredNetworks: List<DiscoveredWifiNetwork> = emptyList(),
    val selectedFilter: NetworkFilter = NetworkFilter.ALL,
    val searchQuery: String = "",
    val isScanning: Boolean = false,
    val scanStatusBanner: String? = null,
    val isThrottled: Boolean = false,
    val lastScanTimestamp: Long? = null,
    val selectedNetwork: DiscoveredWifiNetwork? = null,
    val passwordSlots: List<PasswordSlotState> = (1..4).map { PasswordSlotState(slotNumber = it) },
    val activeSlotIndex: Int = 0,
    val testingState: TestingState = TestingState.READY,
    val verificationResult: ConnectionVerificationResult? = null,
    val allTestsCompleted: Boolean = false,
    val suggestionMessage: String? = null,
    val historyEntries: List<TestHistoryEntry> = emptyList(),
    val settings: AppSettings = AppSettings(),
    val hasPromptedPermissions: Boolean = false
) {
    val isTestInProgress: Boolean
        get() = testingState == TestingState.WAITING_FOR_USER_APPROVAL ||
            testingState == TestingState.CONNECTING ||
            testingState == TestingState.VERIFYING_CONNECTION

    val currentSlotNumber: Int
        get() = activeSlotIndex + 1

    val hasNextPopulatedSlot: Boolean
        get() = ((activeSlotIndex + 1) until 4).any { idx ->
            passwordSlots[idx].value.isNotEmpty()
        }
}

class MainViewModel(application: Application) : AndroidViewModel(application) {

    val permissionManager = PermissionManager(application)
    private val preferencesRepository = PreferencesRepository(application)
    private val scannerEngine = WifiScannerEngine(application, permissionManager)
    private val connectionTester = WifiConnectionTester(application, permissionManager)

    private val _selectedFilter = MutableStateFlow(NetworkFilter.ALL)
    private val _searchQuery = MutableStateFlow("")
    private val _isScanning = MutableStateFlow(false)
    private val _scanStatusBanner = MutableStateFlow<String?>(null)
    private val _selectedNetwork = MutableStateFlow<DiscoveredWifiNetwork?>(null)
    private val _passwordSlots = MutableStateFlow((1..4).map { PasswordSlotState(slotNumber = it) })
    private val _activeSlotIndex = MutableStateFlow(0)
    private val _testingState = MutableStateFlow(TestingState.READY)
    private val _verificationResult = MutableStateFlow<ConnectionVerificationResult?>(null)
    private val _allTestsCompleted = MutableStateFlow(false)
    private val _suggestionMessage = MutableStateFlow<String?>(null)
    private val _hasPromptedPermissions = MutableStateFlow(false)
    private val _permissionSnapshot = MutableStateFlow(permissionManager.getStatusSnapshot())

    private var activeTestJob: Job? = null

    private val baseDataFlow = combine(
        _permissionSnapshot,
        scannerEngine.activeConnection,
        scannerEngine.rawScanResults,
        preferencesRepository.settingsFlow,
        preferencesRepository.historyFlow
    ) { perm, activeConn, rawScans, settings, history ->
        BaseDataTuple(perm, activeConn, rawScans, settings, history)
    }

    private val filterFlow = combine(
        _selectedFilter,
        _searchQuery,
        _isScanning,
        _scanStatusBanner,
        scannerEngine.lastScanTimestamp
    ) { filter, query, scanning, banner, lastTs ->
        FilterTuple(filter, query, scanning, banner, lastTs)
    }

    private val testingFlow = combine(
        _selectedNetwork,
        _passwordSlots,
        _activeSlotIndex,
        _testingState,
        _verificationResult
    ) { selectedNet, slots, activeIdx, state, result ->
        TestingTuple(selectedNet, slots, activeIdx, state, result)
    }

    val uiState: StateFlow<MainUiState> = combine(
        baseDataFlow,
        filterFlow,
        testingFlow,
        _allTestsCompleted,
        combine(
            _suggestionMessage,
            _hasPromptedPermissions,
            scannerEngine.isThrottled
        ) { msg, prompted, throttled -> Triple(msg, prompted, throttled) }
    ) { base, filt, test, allDone, extras ->
        val discovered = scannerEngine.buildDiscoveredNetworks(
            rawResults = base.rawScans,
            activeInfo = base.activeConn,
            groupDuplicateSsids = base.settings.groupDuplicateSsids,
            showHiddenNetworks = base.settings.showHiddenNetworks
        )

        val filtered = applyFilterAndSearch(discovered, filt.filter, filt.query)
        val refreshedSelection = test.selectedNet?.let { current ->
            discovered.find { it.id == current.id } ?: current
        }

        MainUiState(
            permissionSnapshot = base.perm,
            activeConnection = base.activeConn,
            allDiscoveredNetworks = discovered,
            filteredNetworks = filtered,
            selectedFilter = filt.filter,
            searchQuery = filt.query,
            isScanning = filt.scanning,
            scanStatusBanner = filt.banner,
            isThrottled = extras.third,
            lastScanTimestamp = filt.lastTs,
            selectedNetwork = refreshedSelection,
            passwordSlots = test.slots,
            activeSlotIndex = test.activeIdx,
            testingState = test.state,
            verificationResult = test.result,
            allTestsCompleted = allDone,
            suggestionMessage = extras.first,
            historyEntries = base.history,
            settings = base.settings,
            hasPromptedPermissions = extras.second
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = MainUiState(
            permissionSnapshot = permissionManager.getStatusSnapshot()
        )
    )

    init {
        scannerEngine.startMonitoring()

        viewModelScope.launch {
            val saved = preferencesRepository.savedPasswordsFlow.first()
            _passwordSlots.update { current ->
                current.mapIndexed { idx, slot ->
                    slot.copy(value = saved.getOrElse(idx) { "" })
                }
            }
        }

        viewModelScope.launch {
            scannerEngine.observeWifiBroadcasts().collect { (wifiEnabled, updatedFromHardware) ->
                refreshPermissions()
                if (!wifiEnabled) {
                    _isScanning.value = false
                    if (_testingState.value == TestingState.SCANNING) {
                        _testingState.value = if (_selectedNetwork.value != null) {
                            TestingState.NETWORK_SELECTED
                        } else {
                            TestingState.READY
                        }
                    }
                } else if (updatedFromHardware != null) {
                    _isScanning.value = false
                    if (_testingState.value == TestingState.SCANNING) {
                        _testingState.value = if (_selectedNetwork.value != null) {
                            TestingState.NETWORK_SELECTED
                        } else {
                            TestingState.READY
                        }
                    }
                    if (!updatedFromHardware) {
                        _scanStatusBanner.value =
                            "Android Wi-Fi scan throttling active. Displaying latest available hardware scan cache."
                    } else {
                        _scanStatusBanner.value = null
                    }
                }
            }
        }
    }

    fun refreshPermissions(activity: Activity? = null, markPrompted: Boolean = false) {
        if (markPrompted) {
            _hasPromptedPermissions.value = true
        }
        val snapshot = permissionManager.getStatusSnapshot(
            activity = activity,
            hasPromptedBefore = _hasPromptedPermissions.value
        )
        _permissionSnapshot.value = snapshot
        if (snapshot.allRequiredPermissionsGranted && snapshot.isLocationEnabled && snapshot.isWifiEnabled) {
            scannerEngine.refreshCachedScanResults()
        }
    }

    fun scanNetworks() {
        refreshPermissions()
        val snapshot = _permissionSnapshot.value
        if (!snapshot.isWifiEnabled) {
            _scanStatusBanner.value = "Please enable Wi-Fi to discover nearby networks."
            return
        }
        if (!snapshot.allRequiredPermissionsGranted) {
            _scanStatusBanner.value = "Grant Nearby Wi-Fi and Location permissions to scan."
            return
        }
        if (!snapshot.isLocationEnabled) {
            _scanStatusBanner.value = "Enable Android Location Services to receive Wi-Fi scan results."
            return
        }

        _isScanning.value = true
        if (!_selectedNetwork.value?.let { true }.let { it == true }) {
            _testingState.value = TestingState.SCANNING
        }

        when (val result = scannerEngine.triggerScan()) {
            is ScanTriggerResult.Success -> {
                _scanStatusBanner.value = "Hardware Wi-Fi scan requested. Updating nearby networks..."
                _isScanning.value = false
                if (_testingState.value == TestingState.SCANNING) {
                    _testingState.value = if (_selectedNetwork.value != null) {
                        TestingState.NETWORK_SELECTED
                    } else {
                        TestingState.READY
                    }
                }
            }
            is ScanTriggerResult.Throttled -> {
                _isScanning.value = false
                _scanStatusBanner.value = result.message
                if (_testingState.value == TestingState.SCANNING) {
                    _testingState.value = if (_selectedNetwork.value != null) {
                        TestingState.NETWORK_SELECTED
                    } else {
                        TestingState.READY
                    }
                }
            }
            is ScanTriggerResult.Blocked -> {
                _isScanning.value = false
                _scanStatusBanner.value = result.reason
                if (_testingState.value == TestingState.SCANNING) {
                    _testingState.value = if (_selectedNetwork.value != null) {
                        TestingState.NETWORK_SELECTED
                    } else {
                        TestingState.READY
                    }
                }
            }
        }
    }

    fun refreshCachedResults() {
        refreshPermissions()
        scannerEngine.refreshCachedScanResults()
        _scanStatusBanner.value = "Refreshed cached Wi-Fi discovery list."
    }

    fun selectFilter(filter: NetworkFilter) {
        _selectedFilter.value = filter
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectNetwork(network: DiscoveredWifiNetwork) {
        if (uiState.value.isTestInProgress) {
            cancelActiveTest()
        }
        _selectedNetwork.value = network
        _activeSlotIndex.value = 0
        _verificationResult.value = null
        _allTestsCompleted.value = false
        _suggestionMessage.value = null
        _testingState.value = TestingState.NETWORK_SELECTED
        _passwordSlots.update { list ->
            list.map { it.copy(status = SlotTestStatus.UNTESTED, errorMessage = null) }
        }
    }

    fun updatePasswordSlot(slotIndex: Int, newValue: String) {
        if (slotIndex !in 0..3) return
        _passwordSlots.update { current ->
            current.mapIndexed { idx, slot ->
                if (idx == slotIndex) {
                    slot.copy(
                        value = newValue,
                        errorMessage = null,
                        status = if (slot.status == SlotTestStatus.FAILED) SlotTestStatus.UNTESTED else slot.status
                    )
                } else {
                    slot
                }
            }
        }
        if (_allTestsCompleted.value) {
            _allTestsCompleted.value = false
        }
        viewModelScope.launch {
            if (uiState.value.settings.savePasswordsLocally) {
                preferencesRepository.saveLocalPasswords(_passwordSlots.value.map { it.value })
            }
        }
    }

    fun clearPasswordSlot(slotIndex: Int) {
        updatePasswordSlot(slotIndex, "")
    }

    fun startTestFromSlotOne() {
        val network = _selectedNetwork.value ?: return
        val slotOne = _passwordSlots.value[0]
        val validation = WifiFormatters.validateWpaPassword(slotOne.value, network.securityType)
        if (validation != null) {
            _activeSlotIndex.value = 0
            _passwordSlots.update { list ->
                list.mapIndexed { idx, slot ->
                    if (idx == 0) slot.copy(errorMessage = validation) else slot
                }
            }
            return
        }
        _allTestsCompleted.value = false
        _activeSlotIndex.value = 0
        executeSingleSlotTest(network, 0)
    }

    fun retryCurrentPassword() {
        val network = _selectedNetwork.value ?: return
        val idx = _activeSlotIndex.value
        val currentSlot = _passwordSlots.value[idx]
        val validation = WifiFormatters.validateWpaPassword(currentSlot.value, network.securityType)
        if (validation != null) {
            _passwordSlots.update { list ->
                list.mapIndexed { i, slot ->
                    if (i == idx) slot.copy(errorMessage = validation) else slot
                }
            }
            return
        }
        executeSingleSlotTest(network, idx)
    }

    fun tryNextPassword() {
        val network = _selectedNetwork.value ?: return
        val currentIdx = _activeSlotIndex.value
        val nextPopulatedIdx = ((currentIdx + 1) until 4).firstOrNull { idx ->
            _passwordSlots.value[idx].value.isNotEmpty()
        }

        if (nextPopulatedIdx == null) {
            _allTestsCompleted.value = true
            _testingState.value = TestingState.FAILED
            return
        }

        _activeSlotIndex.value = nextPopulatedIdx
        val nextSlot = _passwordSlots.value[nextPopulatedIdx]
        val validation = WifiFormatters.validateWpaPassword(nextSlot.value, network.securityType)
        if (validation != null) {
            _passwordSlots.update { list ->
                list.mapIndexed { i, slot ->
                    if (i == nextPopulatedIdx) {
                        slot.copy(status = SlotTestStatus.FAILED, errorMessage = validation)
                    } else slot
                }
            }
            _verificationResult.value = ConnectionVerificationResult(
                isSuccess = false,
                connectedSsid = null,
                bssid = null,
                actualConnectionStatus = "Validation failed",
                transportType = "Wi-Fi",
                localConnectivityVerified = false,
                hasInternetAccess = false,
                isValidated = false,
                isMetered = false,
                linkSpeedMbps = null,
                frequencyMhz = null,
                ipAddress = null,
                errorCategory = ConnectionErrorCategory.UNSUPPORTED_CONFIGURATION,
                diagnosticMessage = validation
            )
            _testingState.value = TestingState.FAILED
            checkIfAllPopulatedSlotsExhausted()
            return
        }

        executeSingleSlotTest(network, nextPopulatedIdx)
    }

    fun cancelActiveTest() {
        activeTestJob?.cancel()
        connectionTester.cancelCurrentAttempt()
        val idx = _activeSlotIndex.value
        _passwordSlots.update { list ->
            list.mapIndexed { i, slot ->
                if (i == idx && slot.status == SlotTestStatus.ACTIVE) {
                    slot.copy(status = SlotTestStatus.UNTESTED)
                } else slot
            }
        }
        _testingState.value = TestingState.CANCELLED
    }

    fun disconnectTestSession() {
        connectionTester.releaseActiveConnection()
        _verificationResult.value = null
        _testingState.value = if (_selectedNetwork.value != null) {
            TestingState.NETWORK_SELECTED
        } else {
            TestingState.READY
        }
        scannerEngine.refreshCachedScanResults()
    }

    fun suggestCurrentVerifiedNetwork() {
        val network = _selectedNetwork.value ?: return
        val idx = _activeSlotIndex.value
        val pwd = _passwordSlots.value[idx].value
        if (pwd.isEmpty()) return
        val (_, message) = connectionTester.suggestVerifiedNetwork(network, pwd)
        _suggestionMessage.value = message
    }

    private fun executeSingleSlotTest(network: DiscoveredWifiNetwork, slotIdx: Int) {
        activeTestJob?.cancel()
        _verificationResult.value = null
        _suggestionMessage.value = null
        _allTestsCompleted.value = false

        _passwordSlots.update { list ->
            list.mapIndexed { i, slot ->
                if (i == slotIdx) slot.copy(status = SlotTestStatus.ACTIVE, errorMessage = null)
                else slot
            }
        }

        activeTestJob = viewModelScope.launch {
            val timeoutSeconds = uiState.value.settings.connectionTimeoutSeconds
            val password = _passwordSlots.value[slotIdx].value
            val result = connectionTester.testSinglePassword(
                network = network,
                password = password,
                timeoutSeconds = timeoutSeconds,
                onStateChanged = { state ->
                    _testingState.value = state
                }
            )

            _verificationResult.value = result
            if (result.isSuccess) {
                _testingState.value = TestingState.CONNECTED
                _passwordSlots.update { list ->
                    list.mapIndexed { i, slot ->
                        if (i == slotIdx) slot.copy(status = SlotTestStatus.SUCCEEDED, errorMessage = null)
                        else slot
                    }
                }
                scannerEngine.refreshCachedScanResults()
            } else {
                val finalState = if (result.errorCategory == ConnectionErrorCategory.USER_CANCELLED) {
                    TestingState.CANCELLED
                } else {
                    TestingState.FAILED
                }
                _testingState.value = finalState
                _passwordSlots.update { list ->
                    list.mapIndexed { i, slot ->
                        if (i == slotIdx) {
                            slot.copy(
                                status = SlotTestStatus.FAILED,
                                errorMessage = result.errorCategory?.displayTitle ?: "Failed"
                            )
                        } else slot
                    }
                }
                checkIfAllPopulatedSlotsExhausted()
            }

            // Store history strictly WITHOUT any password string
            preferencesRepository.addHistoryEntry(
                TestHistoryEntry(
                    id = UUID.randomUUID().toString(),
                    ssid = network.ssid,
                    bssid = network.bssid,
                    passwordSlotNumber = slotIdx + 1,
                    timestampMillis = System.currentTimeMillis(),
                    resultLabel = when {
                        result.isSuccess -> "CONNECTED"
                        result.errorCategory == ConnectionErrorCategory.USER_CANCELLED -> "CANCELLED"
                        else -> "FAILED"
                    },
                    isSuccess = result.isSuccess,
                    errorCategory = result.errorCategory,
                    diagnosticSummary = result.diagnosticMessage,
                    hasInternetAccess = result.hasInternetAccess
                )
            )
        }
    }

    private fun checkIfAllPopulatedSlotsExhausted() {
        val slots = _passwordSlots.value
        val populated = slots.filter { it.value.isNotEmpty() }
        val remainingUntestedAfterActive = ((_activeSlotIndex.value + 1) until 4).any { idx ->
            slots[idx].value.isNotEmpty() && slots[idx].status == SlotTestStatus.UNTESTED
        }
        val allFourTested = populated.size == 4 && populated.all { it.status == SlotTestStatus.FAILED }
        val reachedEndOfPopulated = _activeSlotIndex.value == 3 && slots[3].status == SlotTestStatus.FAILED
        if (allFourTested || (reachedEndOfPopulated && !remainingUntestedAfterActive)) {
            _allTestsCompleted.value = true
        }
    }

    fun setSavePasswordsLocally(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.updateSavePasswordsLocally(enabled)
            if (enabled) {
                preferencesRepository.saveLocalPasswords(_passwordSlots.value.map { it.value })
            }
        }
    }

    fun wipeSavedPasswords() {
        viewModelScope.launch {
            preferencesRepository.clearSavedPasswords()
            _passwordSlots.update { list ->
                list.map { it.copy(value = "", errorMessage = null, status = SlotTestStatus.UNTESTED) }
            }
        }
    }

    fun setTimeoutSeconds(seconds: Int) {
        viewModelScope.launch {
            preferencesRepository.updateTimeoutSeconds(seconds)
        }
    }

    fun setGroupDuplicateSsids(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.updateGroupDuplicateSsids(enabled)
        }
    }

    fun setShowHiddenNetworks(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.updateShowHiddenNetworks(enabled)
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            preferencesRepository.clearHistory()
        }
    }

    private fun applyFilterAndSearch(
        networks: List<DiscoveredWifiNetwork>,
        filter: NetworkFilter,
        query: String
    ): List<DiscoveredWifiNetwork> {
        val q = query.trim().lowercase()
        return networks.filter { net ->
            val matchesQuery = q.isEmpty() ||
                net.ssid.lowercase().contains(q) ||
                net.bssid.lowercase().contains(q) ||
                net.securityType.displayLabel.lowercase().contains(q)
            val matchesFilter = when (filter) {
                NetworkFilter.ALL -> true
                NetworkFilter.SECURED -> net.securityType.isEncrypted
                NetworkFilter.BAND_5_GHZ -> net.band == NetworkBand.BAND_5_GHZ
                NetworkFilter.BAND_2_4_GHZ -> net.band == NetworkBand.BAND_2_4_GHZ
            }
            matchesQuery && matchesFilter
        }
    }

    override fun onCleared() {
        super.onCleared()
        activeTestJob?.cancel()
        connectionTester.releaseActiveConnection()
        scannerEngine.stopMonitoring()
    }

    private data class BaseDataTuple(
        val perm: PermissionStatusSnapshot,
        val activeConn: ActiveConnectionInfo,
        val rawScans: List<ScanResult>,
        val settings: AppSettings,
        val history: List<TestHistoryEntry>
    )

    private data class FilterTuple(
        val filter: NetworkFilter,
        val query: String,
        val scanning: Boolean,
        val banner: String?,
        val lastTs: Long?
    )

    private data class TestingTuple(
        val selectedNet: DiscoveredWifiNetwork?,
        val slots: List<PasswordSlotState>,
        val activeIdx: Int,
        val state: TestingState,
        val result: ConnectionVerificationResult?
    )
}
