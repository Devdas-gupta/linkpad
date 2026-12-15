package com.btremote.app.ui.screens.touchpad

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.btremote.app.bluetooth.ConsumerUsage
import com.btremote.app.bluetooth.HidKeyCode
import com.btremote.app.bluetooth.HidServiceController
import com.btremote.app.bluetooth.MODIFIER_LEFT_GUI
import com.btremote.app.bluetooth.MouseButtonMask
import com.btremote.app.data.AppPreferences
import com.btremote.app.data.HostProfileRepository
import com.btremote.app.data.PreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class TouchpadViewModel @Inject constructor(
    private val controller: HidServiceController,
    prefs: PreferencesRepository,
    profileRepo: HostProfileRepository
) : ViewModel() {

    val preferences: StateFlow<AppPreferences> = prefs.preferences
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppPreferences.DEFAULT)

    val effectiveTargetOs: StateFlow<String> =
        combine(prefs.preferences, profileRepo.state) { p, profilesState ->
            val profileOs = profilesState.active?.targetOs
            if (!profileOs.isNullOrBlank() && profileOs != "auto") profileOs else p.targetOs
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), "auto")

    private val _gestureHud = MutableStateFlow<Pair<Long, String>?>(null)
    val gestureHud: StateFlow<Pair<Long, String>?> = _gestureHud.asStateFlow()

    fun move(dx: Int, dy: Int) {
        if (!controller.reportSender.isReady()) return
        controller.reportSender.queueMouseMove(dx, dy)
    }

    fun scroll(delta: Int) {
        if (!controller.reportSender.isReady()) return
        controller.reportSender.queueScroll(delta)
    }

    fun hScroll(delta: Int) {
        if (!controller.reportSender.isReady()) return
        controller.reportSender.queueHScroll(delta)
    }

    fun buttonPress(mask: MouseButtonMask, down: Boolean) {
        val sender = controller.reportSender
        if (!sender.isReady()) return
        viewModelScope.launch { sender.sendMouseClick(mask.mask, down) }
    }

    fun tapClick(mask: MouseButtonMask) {
        val sender = controller.reportSender
        if (!sender.isReady()) return
        viewModelScope.launch { sender.tapMouseClick(mask.mask) }
    }

    fun sendConsumer(usage: ConsumerUsage) {
        val sender = controller.reportSender
        if (!sender.isReady()) return
        viewModelScope.launch { sender.sendConsumerKey(usage) }
    }

    /** Sends Super+Tab — standard HID mapping for app-switcher / Recents. */
    fun recentApps() {
        val sender = controller.reportSender
        if (!sender.isReady()) return
        viewModelScope.launch {
            sender.pressShortcut(HidKeyCode.TAB, MODIFIER_LEFT_GUI)
        }
    }

    /**
     * Resolves and dispatches a multi-finger trackpad gesture using the current OS profile
     * and gesture preferences, emitting a brief HUD label for visual confirmation.
     * Returns the resolved label if an action was dispatched.
     */
    fun triggerGesture(gesture: TrackpadGesture): String? {
        val action = TrackpadGestureMapper.resolve(
            gesture = gesture,
            targetOs = effectiveTargetOs.value,
            prefs = preferences.value
        ) ?: return null

        val label = when (action) {
            is GestureHidAction.KeyCombo -> action.label
            is GestureHidAction.MouseClick -> action.label
        }
        _gestureHud.value = System.nanoTime() to label

        val sender = controller.reportSender
        if (sender.isReady()) {
            viewModelScope.launch {
                when (action) {
                    is GestureHidAction.KeyCombo -> sender.pressShortcut(action.keyCode, action.modifiers)
                    is GestureHidAction.MouseClick -> sender.tapMouseClick(action.button.mask)
                }
            }
        }
        return label
    }
}
