package com.btremote.app.ui.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.btremote.app.bluetooth.BluetoothManager
import com.btremote.app.bluetooth.ConnectionState
import com.btremote.app.bluetooth.HidServiceController
import com.btremote.app.data.HostProfileRepository
import com.btremote.app.data.HostProfilesState
import com.btremote.app.data.PairedDeviceEntry
import com.btremote.app.data.PairedDeviceRepository
import com.btremote.app.data.PreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class QuickPairTarget(val name: String, val address: String)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val controller: HidServiceController,
    private val btManager: BluetoothManager,
    private val profileRepo: HostProfileRepository,
    private val pairedRepo: PairedDeviceRepository,
    private val prefsRepo: PreferencesRepository
) : ViewModel() {

    val connectionState: StateFlow<ConnectionState> = controller.connectionState

    val pairedHistory: StateFlow<List<PairedDeviceEntry>> = pairedRepo.devices
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val profilesState: StateFlow<HostProfilesState> = profileRepo.state
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HostProfilesState.DEFAULT)

    val isDeckModeActive: StateFlow<Boolean> =
        combine(prefsRepo.preferences, profileRepo.state) { p, profiles ->
            when (p.remoteMode) {
                "deck" -> true
                "tv" -> false
                else -> {
                    val os = profiles.active?.targetOs?.takeIf { it.isNotBlank() && it != "auto" } ?: p.targetOs
                    os == "steamdeck"
                }
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    val quickPairTarget: StateFlow<QuickPairTarget?> = profileRepo.state
        .map { s ->
            val a = s.active ?: return@map null
            if (a.lastDeviceAddress.isBlank()) null
            else QuickPairTarget(
                name    = a.lastDeviceName.ifBlank { a.name },
                address = a.lastDeviceAddress
            )
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun switchProfile(id: String) {
        viewModelScope.launch { profileRepo.setActive(id) }
    }

    fun quickPair() {
        viewModelScope.launch {
            val a    = profileRepo.state.first().active ?: return@launch
            val addr = a.lastDeviceAddress.takeIf { it.isNotBlank() } ?: return@launch
            if (!btManager.isBluetoothEnabled()) return@launch
            val device = btManager.deviceFromAddress(addr) ?: return@launch
            controller.connect(device)
        }
    }

    /** Switch to a previously-paired device from the dropdown. */
    fun reconnectTo(entry: PairedDeviceEntry) {
        viewModelScope.launch {
            if (!btManager.isBluetoothEnabled()) return@launch
            val device = btManager.deviceFromAddress(entry.address) ?: return@launch
            controller.connect(device)
        }
    }

    /** Disconnect the current session from the connection bar dropdown. */
    fun disconnect() {
        controller.disconnect()
    }

    /** Forget a paired device from the connection bar dropdown. */
    fun forgetDevice(entry: PairedDeviceEntry) {
        viewModelScope.launch { pairedRepo.remove(entry.address) }
    }
}
