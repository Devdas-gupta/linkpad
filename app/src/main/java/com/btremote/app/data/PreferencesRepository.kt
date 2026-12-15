package com.btremote.app.data

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.preferencesDataStore by preferencesDataStore(name = "bt_remote_prefs")

/**
 * A single user-defined shortcut button.
 *
 * @param id      Stable UUID string.
 * @param label   Display name shown on the button (e.g. "Screenshot").
 * @param os      "mac", "win", or "both".
 * @param modifiers Bitmask of HID modifier keys (CTRL/SHIFT/ALT/GUI).
 * @param keyCode HID key code byte value (0x00 = modifier-only combo).
 */
data class CustomShortcut(
    val id: String,
    val label: String,
    val os: String,       // "mac" | "win" | "deck" | "both"
    val modifiers: Int,   // HID modifier bitmask
    val keyCode: Int      // HID key code (0x00–0x65)
) {
    /** Serialises to a single pipe-delimited string for DataStore storage (escaping delimiters). */
    fun serialise(): String {
        val safeId = escapeField(id)
        val safeLabel = escapeField(label)
        val safeOs = escapeField(os)
        return "$safeId|$safeLabel|$safeOs|$modifiers|$keyCode"
    }

    companion object {
        private fun escapeField(value: String): String =
            value.replace("%", "%25").replace("|", "%7C").replace(";", "%3B")

        private fun unescapeField(value: String): String =
            value.replace("%3B", ";").replace("%7C", "|").replace("%25", "%")

        fun deserialise(raw: String): CustomShortcut? {
            val parts = raw.split("|").takeIf { it.size == 5 } ?: return null
            return runCatching {
                CustomShortcut(
                    id        = unescapeField(parts[0]),
                    label     = unescapeField(parts[1]),
                    os        = unescapeField(parts[2]),
                    modifiers = parts[3].toInt(),
                    keyCode   = parts[4].toInt()
                )
            }.getOrNull()
        }

        /** Serialise list → one DataStore string. */
        fun encodeList(list: List<CustomShortcut>): String =
            list.joinToString(";") { it.serialise() }

        /** Deserialise DataStore string → list. */
        fun decodeList(raw: String): List<CustomShortcut> =
            if (raw.isBlank()) emptyList()
            else raw.split(";").mapNotNull { deserialise(it) }
    }
}
data class AppPreferences(
    val pointerSpeed: Int,
    val scrollSpeed: Int,
    val airMouseEnabled: Boolean,
    val airMouseSensitivity: Int,
    val airMouseInvert: Boolean,
    val airMouseShowLeft: Boolean,
    val airMouseShowRight: Boolean,
    val airMouseShowMiddle: Boolean,
    val airMouseShowReset: Boolean,
    /** True = use TYPE_GAME_ROTATION_VECTOR (drift-free). False = raw gyroscope. */
    val airMouseGameMode: Boolean,
    val scrollBarPosition: String,
    val mouseButtonLayout: String,
    val mouseButtonsPosition: String,
    val showShortcutsWin: Boolean,
    val showShortcutsMac: Boolean,
    val showShortcutsDeck: Boolean,
    val showFKeys: Boolean,
    val showArrows: Boolean,
    val showEdit: Boolean,
    val showMediaButtons: Boolean,
    val themeMode: String,
    val keepScreenOn: Boolean,
    val showOverLockScreen: Boolean,
    val touchVibrations: Boolean,
    /**
     * Controls what physical volume buttons do:
     *   "remote"             → send HID Consumer Volume Up/Down to PC
     *   "system"             → pass through to Android (device volume)
     *   "disabled"           → swallow key, do nothing
     *   "left_click"         → both buttons send left mouse click
     *   "right_click"        → both buttons send right mouse click
     *   "up_left_down_right" → Vol Up = left click, Vol Down = right click
     *   "up_right_down_left" → Vol Up = right click, Vol Down = left click
     */
    val volumeButtonAction: String,
    val lastConnectedDeviceAddress: String,
    val directInputMode: Boolean,
    val fullscreenMode: Boolean,
    val showAndroidNavButtons: Boolean,
    val targetOs: String,
    /** True to show persistent status bar notification to prevent OS reclaim. */
    val backgroundServiceNotification: Boolean,
    /** True after the user completes or skips onboarding. */
    val onboardingComplete: Boolean,
    /** User-defined custom shortcut buttons. */
    val customShortcuts: List<CustomShortcut>,
    /** True to show the custom shortcuts row in KeyboardScreen. */
    val showCustomShortcuts: Boolean,
    /** Smooth trackpad acceleration curve for 1-finger cursor movement. */
    val pointerAcceleration: Boolean,
    /** True = content follows finger direction (macOS default). */
    val naturalScrolling: Boolean,
    /** 2-finger pinch/spread sends Cmd/Ctrl + (- / =). */
    val pinchToZoomEnabled: Boolean,
    /** Enable 3-finger and 4-finger trackpad gestures (Mission Control, Spaces, Launchpad, etc.). */
    val multiFingerGesturesEnabled: Boolean,
    /** macOS Accessibility style 3-finger drag (holds left button while dragging with 3 fingers). */
    val threeFingerDragEnabled: Boolean,
    /** Natural swipe direction for 3F Spaces / desktop switches (macOS trackpad style). */
    val naturalGestureSwipes: Boolean,
    /** Action for 3-finger tap: "middle_click" | "lookup" | "mission_control" | "disabled". */
    val threeFingerTapAction: String,
    /** Action for 4-finger tap: "spotlight" | "screenshot" | "notification_center" | "disabled". */
    val fourFingerTapAction: String,
    /** Horizontal 4-finger swipe action: "app_switch" | "browser_nav" | "spaces". */
    val fourFingerHorizontalAction: String,
    /** Remote tab mode preference: "auto" (follows profile), "tv", or "deck". */
    val remoteMode: String
) {
    companion object {
        val DEFAULT = AppPreferences(
            pointerSpeed = 8,
            scrollSpeed = 5,
            airMouseEnabled = false,
            airMouseSensitivity = 8,
            airMouseInvert = false,
            airMouseShowLeft = true,
            airMouseShowRight = true,
            airMouseShowMiddle = false,
            airMouseShowReset = false,
            airMouseGameMode = true,
            scrollBarPosition = "right",
            mouseButtonLayout = "left_right",
            mouseButtonsPosition = "bottom",
            showShortcutsWin = false,
            showShortcutsMac = false,
            showShortcutsDeck = false,
            showFKeys = false,
            showArrows = false,
            showEdit = false,
            showMediaButtons = false,
            themeMode = "system",
            keepScreenOn = false,
            showOverLockScreen = true,
            touchVibrations = true,
            volumeButtonAction = "remote",
            lastConnectedDeviceAddress = "",
            directInputMode = false,
            fullscreenMode = false,
            showAndroidNavButtons = false,
            targetOs = "auto",
            backgroundServiceNotification = false,
            onboardingComplete = false,
            customShortcuts = emptyList(),
            showCustomShortcuts = false,
            pointerAcceleration = true,
            naturalScrolling = true,
            pinchToZoomEnabled = true,
            multiFingerGesturesEnabled = true,
            threeFingerDragEnabled = false,
            naturalGestureSwipes = true,
            threeFingerTapAction = "middle_click",
            fourFingerTapAction = "spotlight",
            fourFingerHorizontalAction = "app_switch",
            remoteMode = "auto"
        )
    }
}

@Singleton
class PreferencesRepository @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val dataStore = context.preferencesDataStore

    private object Keys {
        val POINTER_SPEED          = intPreferencesKey("pointer_speed")
        val SCROLL_SPEED           = intPreferencesKey("scroll_speed")
        val AIR_MOUSE_ENABLED      = booleanPreferencesKey("air_mouse_enabled")
        val AIR_MOUSE_SENSITIVITY  = intPreferencesKey("air_mouse_sensitivity")
        val AIR_MOUSE_INVERT       = booleanPreferencesKey("air_mouse_invert")
        val AIR_MOUSE_SHOW_LEFT    = booleanPreferencesKey("air_mouse_show_left")
        val AIR_MOUSE_SHOW_RIGHT   = booleanPreferencesKey("air_mouse_show_right")
        val AIR_MOUSE_SHOW_MIDDLE  = booleanPreferencesKey("air_mouse_show_middle")
        val AIR_MOUSE_SHOW_RESET   = booleanPreferencesKey("air_mouse_show_reset")
        val AIR_MOUSE_GAME_MODE    = booleanPreferencesKey("air_mouse_game_mode")
        val SCROLL_BAR_POSITION    = stringPreferencesKey("scroll_bar_position")
        val MOUSE_BUTTON_LAYOUT    = stringPreferencesKey("mouse_button_layout")
        val MOUSE_BUTTONS_POSITION = stringPreferencesKey("mouse_buttons_position")
        val SHOW_SHORTCUTS_WIN     = booleanPreferencesKey("show_shortcuts_win")
        val SHOW_SHORTCUTS_MAC     = booleanPreferencesKey("show_shortcuts_mac")
        val SHOW_SHORTCUTS_DECK    = booleanPreferencesKey("show_shortcuts_deck")
        val SHOW_FKEYS             = booleanPreferencesKey("show_fkeys")
        val SHOW_ARROWS            = booleanPreferencesKey("show_arrows")
        val SHOW_EDIT              = booleanPreferencesKey("show_edit")
        val SHOW_MEDIA_BUTTONS     = booleanPreferencesKey("show_media_buttons")
        val THEME_MODE             = stringPreferencesKey("theme_mode")
        val KEEP_SCREEN_ON         = booleanPreferencesKey("keep_screen_on")
        val SHOW_OVER_LOCK_SCREEN  = booleanPreferencesKey("show_over_lock_screen")
        val TOUCH_VIBRATIONS       = booleanPreferencesKey("touch_vibrations")
        val VOLUME_BUTTON_ACTION   = stringPreferencesKey("volume_button_action")
        val LAST_DEVICE_ADDRESS    = stringPreferencesKey("last_connected_device_address")
        val DIRECT_INPUT_MODE      = booleanPreferencesKey("direct_input_mode")
        val FULLSCREEN_MODE        = booleanPreferencesKey("fullscreen_mode")
        val SHOW_ANDROID_NAV_BUTTONS = booleanPreferencesKey("show_android_nav_buttons")
        val TARGET_OS              = stringPreferencesKey("target_os")
        val BACKGROUND_SERVICE_NOTIFICATION = booleanPreferencesKey("background_service_notification")
        val ONBOARDING_COMPLETE    = booleanPreferencesKey("onboarding_complete")
        val CUSTOM_SHORTCUTS       = stringPreferencesKey("custom_shortcuts")
        val SHOW_CUSTOM_SHORTCUTS  = booleanPreferencesKey("show_custom_shortcuts")
        val POINTER_ACCELERATION   = booleanPreferencesKey("pointer_acceleration")
        val NATURAL_SCROLLING      = booleanPreferencesKey("natural_scrolling")
        val PINCH_TO_ZOOM          = booleanPreferencesKey("pinch_to_zoom")
        val MULTI_FINGER_GESTURES  = booleanPreferencesKey("multi_finger_gestures")
        val THREE_FINGER_DRAG      = booleanPreferencesKey("three_finger_drag")
        val NATURAL_GESTURE_SWIPES = booleanPreferencesKey("natural_gesture_swipes")
        val THREE_FINGER_TAP_ACTION = stringPreferencesKey("three_finger_tap_action")
        val FOUR_FINGER_TAP_ACTION = stringPreferencesKey("four_finger_tap_action")
        val FOUR_FINGER_HORIZ_ACTION = stringPreferencesKey("four_finger_horiz_action")
        val REMOTE_MODE            = stringPreferencesKey("remote_mode")
    }

    val preferences: Flow<AppPreferences> = dataStore.data.map { it.toAppPreferences() }

    private fun Preferences.toAppPreferences() = AppPreferences(
        pointerSpeed              = this[Keys.POINTER_SPEED] ?: 8,
        scrollSpeed               = this[Keys.SCROLL_SPEED] ?: 5,
        airMouseEnabled           = this[Keys.AIR_MOUSE_ENABLED] ?: false,
        airMouseSensitivity       = this[Keys.AIR_MOUSE_SENSITIVITY] ?: 8,
        airMouseInvert            = this[Keys.AIR_MOUSE_INVERT] ?: false,
        airMouseShowLeft          = this[Keys.AIR_MOUSE_SHOW_LEFT] ?: true,
        airMouseShowRight         = this[Keys.AIR_MOUSE_SHOW_RIGHT] ?: true,
        airMouseShowMiddle        = this[Keys.AIR_MOUSE_SHOW_MIDDLE] ?: false,
        airMouseShowReset         = this[Keys.AIR_MOUSE_SHOW_RESET] ?: false,
        airMouseGameMode          = this[Keys.AIR_MOUSE_GAME_MODE] ?: true,
        scrollBarPosition         = this[Keys.SCROLL_BAR_POSITION] ?: "right",
        mouseButtonLayout         = this[Keys.MOUSE_BUTTON_LAYOUT] ?: "left_right",
        mouseButtonsPosition      = this[Keys.MOUSE_BUTTONS_POSITION] ?: "bottom",
        showShortcutsWin          = this[Keys.SHOW_SHORTCUTS_WIN] ?: false,
        showShortcutsMac          = this[Keys.SHOW_SHORTCUTS_MAC] ?: false,
        showShortcutsDeck         = this[Keys.SHOW_SHORTCUTS_DECK] ?: false,
        showFKeys                 = this[Keys.SHOW_FKEYS] ?: false,
        showArrows                = this[Keys.SHOW_ARROWS] ?: false,
        showEdit                  = this[Keys.SHOW_EDIT] ?: false,
        showMediaButtons          = this[Keys.SHOW_MEDIA_BUTTONS] ?: false,
        themeMode                 = this[Keys.THEME_MODE] ?: "system",
        keepScreenOn              = this[Keys.KEEP_SCREEN_ON] ?: false,
        showOverLockScreen        = this[Keys.SHOW_OVER_LOCK_SCREEN] ?: true,
        touchVibrations           = this[Keys.TOUCH_VIBRATIONS] ?: true,
        volumeButtonAction        = this[Keys.VOLUME_BUTTON_ACTION] ?: "remote",
        lastConnectedDeviceAddress = this[Keys.LAST_DEVICE_ADDRESS] ?: "",
        directInputMode           = this[Keys.DIRECT_INPUT_MODE] ?: false,
        fullscreenMode            = this[Keys.FULLSCREEN_MODE] ?: false,
        showAndroidNavButtons     = this[Keys.SHOW_ANDROID_NAV_BUTTONS] ?: false,
        targetOs                  = this[Keys.TARGET_OS] ?: "auto",
        backgroundServiceNotification = this[Keys.BACKGROUND_SERVICE_NOTIFICATION] ?: false,
        onboardingComplete        = this[Keys.ONBOARDING_COMPLETE] ?: false,
        customShortcuts           = CustomShortcut.decodeList(this[Keys.CUSTOM_SHORTCUTS] ?: ""),
        showCustomShortcuts       = this[Keys.SHOW_CUSTOM_SHORTCUTS] ?: false,
        pointerAcceleration       = this[Keys.POINTER_ACCELERATION] ?: true,
        naturalScrolling          = this[Keys.NATURAL_SCROLLING] ?: true,
        pinchToZoomEnabled        = this[Keys.PINCH_TO_ZOOM] ?: true,
        multiFingerGesturesEnabled = this[Keys.MULTI_FINGER_GESTURES] ?: true,
        threeFingerDragEnabled    = this[Keys.THREE_FINGER_DRAG] ?: false,
        naturalGestureSwipes      = this[Keys.NATURAL_GESTURE_SWIPES] ?: true,
        threeFingerTapAction      = this[Keys.THREE_FINGER_TAP_ACTION] ?: "middle_click",
        fourFingerTapAction       = this[Keys.FOUR_FINGER_TAP_ACTION] ?: "spotlight",
        fourFingerHorizontalAction = this[Keys.FOUR_FINGER_HORIZ_ACTION] ?: "app_switch",
        remoteMode                = this[Keys.REMOTE_MODE] ?: "auto"
    )

    suspend fun setPointerSpeed(value: Int)           = dataStore.edit { it[Keys.POINTER_SPEED] = value }
    suspend fun setScrollSpeed(value: Int)            = dataStore.edit { it[Keys.SCROLL_SPEED] = value }
    suspend fun setAirMouseEnabled(value: Boolean)    = dataStore.edit { it[Keys.AIR_MOUSE_ENABLED] = value }
    suspend fun setAirMouseSensitivity(value: Int)    = dataStore.edit { it[Keys.AIR_MOUSE_SENSITIVITY] = value }
    suspend fun setAirMouseInvert(value: Boolean)     = dataStore.edit { it[Keys.AIR_MOUSE_INVERT] = value }
    suspend fun setAirMouseShowLeft(value: Boolean)   = dataStore.edit { it[Keys.AIR_MOUSE_SHOW_LEFT] = value }
    suspend fun setAirMouseShowRight(value: Boolean)  = dataStore.edit { it[Keys.AIR_MOUSE_SHOW_RIGHT] = value }
    suspend fun setAirMouseShowMiddle(value: Boolean) = dataStore.edit { it[Keys.AIR_MOUSE_SHOW_MIDDLE] = value }
    suspend fun setAirMouseShowReset(value: Boolean)  = dataStore.edit { it[Keys.AIR_MOUSE_SHOW_RESET] = value }
    suspend fun setAirMouseGameMode(value: Boolean)   = dataStore.edit { it[Keys.AIR_MOUSE_GAME_MODE] = value }
    suspend fun setScrollBarPosition(value: String)   = dataStore.edit { it[Keys.SCROLL_BAR_POSITION] = value }
    suspend fun setMouseButtonLayout(value: String)   = dataStore.edit { it[Keys.MOUSE_BUTTON_LAYOUT] = value }
    suspend fun setMouseButtonsPosition(value: String)= dataStore.edit { it[Keys.MOUSE_BUTTONS_POSITION] = value }
    suspend fun setShowShortcutsWin(value: Boolean)   = dataStore.edit { it[Keys.SHOW_SHORTCUTS_WIN] = value }
    suspend fun setShowShortcutsMac(value: Boolean)   = dataStore.edit { it[Keys.SHOW_SHORTCUTS_MAC] = value }
    suspend fun setShowShortcutsDeck(value: Boolean)  = dataStore.edit { it[Keys.SHOW_SHORTCUTS_DECK] = value }
    suspend fun setShowFKeys(value: Boolean)          = dataStore.edit { it[Keys.SHOW_FKEYS] = value }
    suspend fun setShowArrows(value: Boolean)         = dataStore.edit { it[Keys.SHOW_ARROWS] = value }
    suspend fun setShowEdit(value: Boolean)           = dataStore.edit { it[Keys.SHOW_EDIT] = value }
    suspend fun setShowMediaButtons(value: Boolean)   = dataStore.edit { it[Keys.SHOW_MEDIA_BUTTONS] = value }
    suspend fun setThemeMode(value: String)           = dataStore.edit { it[Keys.THEME_MODE] = value }
    suspend fun setKeepScreenOn(value: Boolean)       = dataStore.edit { it[Keys.KEEP_SCREEN_ON] = value }
    suspend fun setShowOverLockScreen(value: Boolean) = dataStore.edit { it[Keys.SHOW_OVER_LOCK_SCREEN] = value }
    suspend fun setTouchVibrations(value: Boolean)    = dataStore.edit { it[Keys.TOUCH_VIBRATIONS] = value }
    suspend fun setVolumeButtonAction(value: String)  = dataStore.edit { it[Keys.VOLUME_BUTTON_ACTION] = value }
    suspend fun setLastConnectedDeviceAddress(value: String) = dataStore.edit { it[Keys.LAST_DEVICE_ADDRESS] = value }
    suspend fun setDirectInputMode(value: Boolean)    = dataStore.edit { it[Keys.DIRECT_INPUT_MODE] = value }
    suspend fun setFullscreenMode(value: Boolean)     = dataStore.edit { it[Keys.FULLSCREEN_MODE] = value }
    suspend fun setShowAndroidNavButtons(value: Boolean) = dataStore.edit { it[Keys.SHOW_ANDROID_NAV_BUTTONS] = value }
    suspend fun setTargetOs(value: String)            = dataStore.edit { it[Keys.TARGET_OS] = value }
    suspend fun setBackgroundServiceNotification(value: Boolean) = dataStore.edit { it[Keys.BACKGROUND_SERVICE_NOTIFICATION] = value }
    suspend fun setOnboardingComplete(value: Boolean) = dataStore.edit { it[Keys.ONBOARDING_COMPLETE] = value }
    suspend fun setCustomShortcuts(list: List<CustomShortcut>) =
        dataStore.edit { it[Keys.CUSTOM_SHORTCUTS] = CustomShortcut.encodeList(list) }
    suspend fun updateCustomShortcuts(transform: (List<CustomShortcut>) -> List<CustomShortcut>) {
        dataStore.edit {
            val current = CustomShortcut.decodeList(it[Keys.CUSTOM_SHORTCUTS] ?: "")
            it[Keys.CUSTOM_SHORTCUTS] = CustomShortcut.encodeList(transform(current))
        }
    }
    suspend fun setShowCustomShortcuts(value: Boolean) = dataStore.edit { it[Keys.SHOW_CUSTOM_SHORTCUTS] = value }
    suspend fun setPointerAcceleration(value: Boolean) = dataStore.edit { it[Keys.POINTER_ACCELERATION] = value }
    suspend fun setNaturalScrolling(value: Boolean) = dataStore.edit { it[Keys.NATURAL_SCROLLING] = value }
    suspend fun setPinchToZoomEnabled(value: Boolean) = dataStore.edit { it[Keys.PINCH_TO_ZOOM] = value }
    suspend fun setMultiFingerGesturesEnabled(value: Boolean) = dataStore.edit { it[Keys.MULTI_FINGER_GESTURES] = value }
    suspend fun setThreeFingerDragEnabled(value: Boolean) = dataStore.edit { it[Keys.THREE_FINGER_DRAG] = value }
    suspend fun setNaturalGestureSwipes(value: Boolean) = dataStore.edit { it[Keys.NATURAL_GESTURE_SWIPES] = value }
    suspend fun setThreeFingerTapAction(value: String) = dataStore.edit { it[Keys.THREE_FINGER_TAP_ACTION] = value }
    suspend fun setFourFingerTapAction(value: String) = dataStore.edit { it[Keys.FOUR_FINGER_TAP_ACTION] = value }
    suspend fun setFourFingerHorizontalAction(value: String) = dataStore.edit { it[Keys.FOUR_FINGER_HORIZ_ACTION] = value }
    suspend fun setRemoteMode(value: String) = dataStore.edit { it[Keys.REMOTE_MODE] = value }
}
