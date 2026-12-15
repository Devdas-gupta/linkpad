package com.btremote.app.ui.screens.connect

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.btremote.app.bluetooth.BluetoothManager
import com.btremote.app.bluetooth.ConnectionState
import com.btremote.app.bluetooth.DiscoveredDevice
import com.btremote.app.bluetooth.HidServiceController
import com.btremote.app.bluetooth.deviceName
import com.btremote.app.data.HostProfileRepository
import com.btremote.app.data.PairedDeviceEntry
import com.btremote.app.data.PairedDeviceRepository
import com.btremote.app.data.PreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class ConnectViewModel @Inject constructor(
    private val btManager: BluetoothManager,
    private val controller: HidServiceController,
    private val pairedRepo: PairedDeviceRepository,
    private val prefs: PreferencesRepository,
    private val profileRepo: HostProfileRepository
) : ViewModel() {

    val scanResults: StateFlow<List<DiscoveredDevice>> = btManager.scanResults
    val scanning: StateFlow<Boolean> = btManager.scanning
    val connectionState: StateFlow<ConnectionState> = controller.connectionState
    val appRegistered: StateFlow<Boolean> = controller.appRegistered

    private val _bluetoothEnabled = MutableStateFlow(btManager.isBluetoothEnabled())
    val bluetoothEnabled: StateFlow<Boolean> = _bluetoothEnabled.asStateFlow()

    val pairedHistory: StateFlow<List<PairedDeviceEntry>> = pairedRepo.devices
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    @Volatile
    private var autoConnectTried = false

    @Volatile
    private var pendingFallbackName: Pair<String, String>? = null

    init {
        viewModelScope.launch {
            controller.appRegistered.collect { ready ->
                if (ready && !autoConnectTried) {
                    val state = controller.connectionState.value
                    if (state is ConnectionState.Idle || state is ConnectionState.Disconnected) {
                        tryAutoConnect()
                    }
                }
            }
        }
        viewModelScope.launch {
            controller.connectionState.collect { state ->
                if (state is ConnectionState.Connected) {
                    val addr = state.device.address
                    val btName = state.deviceName
                    val fallback = pendingFallbackName?.takeIf { it.first.equals(addr, ignoreCase = true) }?.second
                    val name = btName?.takeIf { it.isNotBlank() } ?: fallback ?: addr
                    pairedRepo.addOrPromote(PairedDeviceEntry(name, addr))
                    prefs.setLastConnectedDeviceAddress(addr)
                    val active = profileRepo.state.first().active
                    if (active != null) {
                        profileRepo.setLastDevice(active.id, addr, name)
                    }
                }
            }
        }
    }

    fun refreshBluetoothEnabled() {
        _bluetoothEnabled.value = btManager.isBluetoothEnabled()
    }

    fun startScan() = btManager.startScan()
    fun stopScan() = btManager.stopScan()

    fun supportsBluetooth(): Boolean = btManager.isBluetoothSupported()

    private suspend fun tryAutoConnect() {
        autoConnectTried = true
        val active = profileRepo.state.first().active
        val addr = active?.lastDeviceAddress?.takeIf { it.isNotBlank() }
            ?: prefs.preferences.first().lastConnectedDeviceAddress
        if (addr.isBlank()) return
        if (!btManager.isBluetoothEnabled()) return
        val device = btManager.deviceFromAddress(addr) ?: return
        controller.connect(device)
    }

    fun connect(device: DiscoveredDevice) {
        pendingFallbackName = device.address to device.name
        controller.connect(device.raw)
    }

    fun reconnect(entry: PairedDeviceEntry) {
        val device = btManager.deviceFromAddress(entry.address) ?: return
        pendingFallbackName = entry.address to entry.name
        controller.connect(device)
    }

    fun quickReconnect() {
        viewModelScope.launch {
            val active = profileRepo.state.first().active ?: return@launch
            val addr = active.lastDeviceAddress.takeIf { it.isNotBlank() } ?: return@launch
            val device = btManager.deviceFromAddress(addr) ?: return@launch
            pendingFallbackName = addr to active.lastDeviceName
            controller.connect(device)
        }
    }

    fun disconnect() = controller.disconnect()

    fun forget(entry: PairedDeviceEntry) {
        viewModelScope.launch { pairedRepo.remove(entry.address) }
    }
}
