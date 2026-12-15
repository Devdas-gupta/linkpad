package com.btremote.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.KeyEvent
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.lifecycleScope
import com.btremote.app.bluetooth.ConnectionState
import com.btremote.app.bluetooth.ConsumerUsage
import com.btremote.app.bluetooth.DirectInputKeyMapper
import com.btremote.app.bluetooth.HidServiceController
import com.btremote.app.bluetooth.MouseButtonMask
import com.btremote.app.data.PreferencesRepository
import com.btremote.app.ui.navigation.BTRemoteNavGraph
import com.btremote.app.ui.theme.BTRemoteTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject lateinit var controller: HidServiceController
    @Inject lateinit var preferencesRepository: PreferencesRepository

    @Volatile
    private var serviceStarted: Boolean = false

    // Cache volumeButtonAction & directInputMode as StateFlows for synchronous key handlers
    private lateinit var volumeActionFlow: StateFlow<String>
    private lateinit var directInputFlow: StateFlow<Boolean>

    private val permLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        if (grants[Manifest.permission.BLUETOOTH_CONNECT] == true) {
            startServiceOnce()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        volumeActionFlow = preferencesRepository.preferences
            .map { it.volumeButtonAction }
            .stateIn(lifecycleScope, SharingStarted.Eagerly, "remote")
        directInputFlow = preferencesRepository.preferences
            .map { it.directInputMode }
            .stateIn(lifecycleScope, SharingStarted.Eagerly, false)
        ensurePermissionsAndStart()

        setContent {
            val prefs by preferencesRepository.preferences.collectAsState(initial = null)
            val themeMode = prefs?.themeMode ?: "system"
            val hapticsEnabled = prefs?.touchVibrations ?: true

            LaunchedEffect(prefs?.keepScreenOn) {
                if (prefs?.keepScreenOn == true) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
            }
            LaunchedEffect(prefs?.showOverLockScreen) {
                applyOverLockScreen(prefs?.showOverLockScreen ?: false)
            }
            LaunchedEffect(prefs?.fullscreenMode) {
                applyFullscreen(prefs?.fullscreenMode ?: false)
            }

            val onboardingDone = prefs?.onboardingComplete

            BTRemoteTheme(themeMode = themeMode, hapticsEnabled = hapticsEnabled) {
                val start = when (onboardingDone) {
                    false -> com.btremote.app.ui.navigation.Routes.ONBOARDING
                    true  -> com.btremote.app.ui.navigation.Routes.HOME
                    null  -> null
                }
                if (start != null) {
                    androidx.compose.runtime.key(start) {
                        BTRemoteNavGraph(startDestination = start)
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (!serviceStarted && hasBluetoothPermissions()) {
            startServiceOnce()
        }
    }

    private fun ensurePermissionsAndStart() {
        val toRequest = mutableListOf<String>()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
                toRequest.add(Manifest.permission.BLUETOOTH_CONNECT)
            }
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_SCAN) != PackageManager.PERMISSION_GRANTED) {
                toRequest.add(Manifest.permission.BLUETOOTH_SCAN)
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                toRequest.add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        if (hasBluetoothPermissions()) {
            startServiceOnce()
        }
        if (toRequest.isNotEmpty()) {
            permLauncher.launch(toRequest.toTypedArray())
        }
    }

    private fun hasBluetoothPermissions(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        val connect = ContextCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_CONNECT)
        return connect == PackageManager.PERMISSION_GRANTED
    }

    private fun startServiceOnce() {
        if (serviceStarted) return
        serviceStarted = true
        lifecycleScope.launch {
            val bgRun = preferencesRepository.preferences.first().backgroundServiceNotification
            controller.start(bgRun)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
    }

    override fun onDestroy() {
        super.onDestroy()
        if (isFinishing && serviceStarted) {
            controller.stop()
        }
    }

    private fun handleDirectInputEvent(event: KeyEvent): Boolean {
        if (!directInputFlow.value) return false
        if (controller.connectionState.value !is ConnectionState.Connected) return false
        val sender = controller.reportSender
        if (!sender.isReady()) return false

        // Keep Android back & volume buttons behaving per their dedicated handlers
        val code = event.keyCode
        if (code == KeyEvent.KEYCODE_BACK ||
            code == KeyEvent.KEYCODE_VOLUME_UP ||
            code == KeyEvent.KEYCODE_VOLUME_DOWN ||
            code == KeyEvent.KEYCODE_POWER
        ) {
            return false
        }

        // Only intercept physical/hardware keyboard events when Direct Input Mode is on
        val isHardwareSource = (event.deviceId > 0) &&
            (event.flags and KeyEvent.FLAG_SOFT_KEYBOARD == 0)
        if (!isHardwareSource) return false

        val mapped = DirectInputKeyMapper.mapKey(code, event.metaState) ?: return false
        when (event.action) {
            KeyEvent.ACTION_DOWN -> {
                if (event.repeatCount == 0) {
                    lifecycleScope.launch { sender.keyDown(mapped.keyCode, mapped.modifiers) }
                }
                return true
            }
            KeyEvent.ACTION_UP -> {
                lifecycleScope.launch { sender.keyUp(mapped.keyCode, mapped.modifiers) }
                return true
            }
        }
        return false
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (handleVolumeKey(keyCode, true)) return true
        if (event != null && handleDirectInputEvent(event)) return true
        return super.onKeyDown(keyCode, event)
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent?): Boolean {
        if (keyCode == KeyEvent.KEYCODE_VOLUME_UP || keyCode == KeyEvent.KEYCODE_VOLUME_DOWN) {
            if (controller.connectionState.value is ConnectionState.Connected) {
                val action = lastVolumeAction
                if (action != "system") return true
            }
        }
        if (event != null && handleDirectInputEvent(event)) return true
        return super.onKeyUp(keyCode, event)
    }

    @Volatile
    private var lastVolumeAction: String = "remote"

    private fun handleVolumeKey(keyCode: Int, isDown: Boolean): Boolean {
        val isVolume = keyCode == KeyEvent.KEYCODE_VOLUME_UP || keyCode == KeyEvent.KEYCODE_VOLUME_DOWN
        if (!isVolume) return false

        val state = controller.connectionState.value
        if (state !is ConnectionState.Connected) return false

        // BUG 19 — Read volumeButtonAction synchronously from cached StateFlow (no async race)
        val action = volumeActionFlow.value
        lastVolumeAction = action
        if (isDown) {
            when (action) {
                "remote" -> {
                    val usage = if (keyCode == KeyEvent.KEYCODE_VOLUME_UP) ConsumerUsage.VOLUME_UP else ConsumerUsage.VOLUME_DOWN
                    lifecycleScope.launch { controller.reportSender.sendConsumerKey(usage) }
                }
                "left_click" -> {
                    lifecycleScope.launch {
                        controller.reportSender.tapMouseClick(MouseButtonMask.LEFT.mask)
                    }
                }
                "right_click" -> {
                    lifecycleScope.launch {
                        controller.reportSender.tapMouseClick(MouseButtonMask.RIGHT.mask)
                    }
                }
                "up_left_down_right" -> {
                    val mask = if (keyCode == KeyEvent.KEYCODE_VOLUME_UP)
                        MouseButtonMask.LEFT.mask else MouseButtonMask.RIGHT.mask
                    lifecycleScope.launch { controller.reportSender.tapMouseClick(mask) }
                }
                "up_right_down_left" -> {
                    val mask = if (keyCode == KeyEvent.KEYCODE_VOLUME_UP)
                        MouseButtonMask.RIGHT.mask else MouseButtonMask.LEFT.mask
                    lifecycleScope.launch { controller.reportSender.tapMouseClick(mask) }
                }
                "disabled" -> { }
                else -> { }
            }
        }
        return action != "system"
    }

    private fun applyOverLockScreen(enable: Boolean) {
        setShowWhenLocked(enable)
        setTurnScreenOn(enable)
    }

    private fun applyFullscreen(enable: Boolean) {
        val insetsController = WindowCompat.getInsetsController(window, window.decorView)
        if (enable) {
            insetsController.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            insetsController.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            insetsController.show(WindowInsetsCompat.Type.systemBars())
        }
    }
}
