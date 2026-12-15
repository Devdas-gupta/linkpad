package com.btremote.app.ui.screens.tv

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.btremote.app.bluetooth.ConsumerUsage
import com.btremote.app.bluetooth.HidKeyCode
import com.btremote.app.bluetooth.HidServiceController
import com.btremote.app.bluetooth.MODIFIER_LEFT_ALT
import com.btremote.app.bluetooth.MODIFIER_LEFT_CTRL
import com.btremote.app.bluetooth.MODIFIER_LEFT_GUI
import com.btremote.app.bluetooth.MODIFIER_LEFT_SHIFT
import com.btremote.app.data.HostProfileRepository
import com.btremote.app.data.PreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class TvRemoteViewModel @Inject constructor(
    private val controller: HidServiceController,
    private val prefs: PreferencesRepository,
    profileRepo: HostProfileRepository
) : ViewModel() {

    val isDeckMode: StateFlow<Boolean> =
        combine(prefs.preferences, profileRepo.state) { p, profiles ->
            when (p.remoteMode) {
                "deck" -> true
                "tv" -> false
                else -> {
                    val os = profiles.active?.targetOs?.takeIf { it.isNotBlank() && it != "auto" } ?: p.targetOs
                    os == "steamdeck"
                }
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    fun setDeckMode(deck: Boolean) {
        viewModelScope.launch { prefs.setRemoteMode(if (deck) "deck" else "tv") }
    }

    private fun sender() = controller.reportSender

    /** Every key routes through these guards so presses no-op while offline. */
    private fun key(code: HidKeyCode, modifiers: Int = 0) = viewModelScope.launch {
        val s = sender()
        if (!s.isReady()) return@launch
        if (modifiers != 0) s.pressShortcut(code, modifiers)
        else s.pressAndRelease(code)
    }

    private fun consumer(usage: ConsumerUsage) = viewModelScope.launch {
        val s = sender()
        if (!s.isReady()) return@launch
        s.sendConsumerKey(usage)
    }

    // ── Shared / TV Remote controls ──────────────────────────────────────────
    fun dpadUp()     = key(HidKeyCode.UP_ARROW)
    fun dpadDown()   = key(HidKeyCode.DOWN_ARROW)
    fun dpadLeft()   = key(HidKeyCode.LEFT_ARROW)
    fun dpadRight()  = key(HidKeyCode.RIGHT_ARROW)
    fun dpadOk()     = key(HidKeyCode.ENTER)
    fun back()       = consumer(ConsumerUsage.AC_BACK)
    fun home()       = consumer(ConsumerUsage.AC_HOME)
    fun menu()       = key(HidKeyCode.ESCAPE)
    fun volumeUp()   = consumer(ConsumerUsage.VOLUME_UP)
    fun volumeDown() = consumer(ConsumerUsage.VOLUME_DOWN)
    fun mute()       = consumer(ConsumerUsage.MUTE)
    fun playPause()  = consumer(ConsumerUsage.PLAY_PAUSE)
    fun nextTrack()  = consumer(ConsumerUsage.NEXT_TRACK)
    fun prevTrack()  = consumer(ConsumerUsage.PREV_TRACK)
    fun channelUp()  = key(HidKeyCode.PAGE_UP)
    fun channelDown()= key(HidKeyCode.PAGE_DOWN)
    fun power()      = consumer(ConsumerUsage.POWER)
    fun inputSource()= consumer(ConsumerUsage.INPUT_SELECT)

    fun colorRed()    = key(HidKeyCode.F1)
    fun colorGreen()  = key(HidKeyCode.F2)
    fun colorYellow() = key(HidKeyCode.F3)
    fun colorBlue()   = key(HidKeyCode.F4)

    fun numKey(n: Int) = key(
        when (n) {
            1 -> HidKeyCode.NUM_1; 2 -> HidKeyCode.NUM_2; 3 -> HidKeyCode.NUM_3
            4 -> HidKeyCode.NUM_4; 5 -> HidKeyCode.NUM_5; 6 -> HidKeyCode.NUM_6
            7 -> HidKeyCode.NUM_7; 8 -> HidKeyCode.NUM_8; 9 -> HidKeyCode.NUM_9
            else -> HidKeyCode.NUM_0
        }
    )

    // ── Steam Deck Gaming + Desktop Mode controls ────────────────────────────
    fun deckSteamMenu()    = key(HidKeyCode.NUM_1, MODIFIER_LEFT_CTRL)
    fun deckQuickAccess()  = key(HidKeyCode.NUM_2, MODIFIER_LEFT_CTRL)
    fun deckOverlay()      = key(HidKeyCode.TAB, MODIFIER_LEFT_SHIFT)
    fun deckScreenshot()   = key(HidKeyCode.F12)
    fun deckL1()           = key(HidKeyCode.NUM_4, MODIFIER_LEFT_CTRL)
    fun deckR1()           = key(HidKeyCode.NUM_5, MODIFIER_LEFT_CTRL)
    fun deckOptions()      = key(HidKeyCode.NUM_0, MODIFIER_LEFT_CTRL)
    fun deckButtonA()      = key(HidKeyCode.ENTER)
    fun deckButtonB()      = key(HidKeyCode.ESCAPE)
    fun deckButtonX()      = key(HidKeyCode.BACKSPACE)
    fun deckButtonY()      = key(HidKeyCode.NUM_8, MODIFIER_LEFT_CTRL)
    fun deckFullscreen()   = key(HidKeyCode.ENTER, MODIFIER_LEFT_ALT)
    fun deckAppSwitch()    = key(HidKeyCode.TAB, MODIFIER_LEFT_ALT)
    fun deckKRunner()      = key(HidKeyCode.SPACE, MODIFIER_LEFT_ALT)
    fun deckOverview()     = key(HidKeyCode.W, MODIFIER_LEFT_GUI)
    fun deckDesktop()      = key(HidKeyCode.D, MODIFIER_LEFT_GUI)
    fun deckSuper()        = key(HidKeyCode.NONE, MODIFIER_LEFT_GUI)
    fun deckTermCopy()     = key(HidKeyCode.C, MODIFIER_LEFT_CTRL or MODIFIER_LEFT_SHIFT)
    fun deckTermPaste()    = key(HidKeyCode.V, MODIFIER_LEFT_CTRL or MODIFIER_LEFT_SHIFT)
    fun deckWasdUp()       = key(HidKeyCode.W)
    fun deckWasdDown()     = key(HidKeyCode.S)
    fun deckWasdLeft()     = key(HidKeyCode.A)
    fun deckWasdRight()    = key(HidKeyCode.D)
    fun deckBrightnessUp() = consumer(ConsumerUsage.BRIGHTNESS_UP)
    fun deckBrightnessDn() = consumer(ConsumerUsage.BRIGHTNESS_DOWN)
    fun deckSleep()        = consumer(ConsumerUsage.SLEEP)

    fun isReady() = sender().isReady()
}
