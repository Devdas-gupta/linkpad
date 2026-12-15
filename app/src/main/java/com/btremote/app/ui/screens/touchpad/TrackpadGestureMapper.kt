package com.btremote.app.ui.screens.touchpad

import com.btremote.app.bluetooth.HidKeyCode
import com.btremote.app.bluetooth.MODIFIER_LEFT_ALT
import com.btremote.app.bluetooth.MODIFIER_LEFT_CTRL
import com.btremote.app.bluetooth.MODIFIER_LEFT_GUI
import com.btremote.app.bluetooth.MODIFIER_LEFT_SHIFT
import com.btremote.app.bluetooth.MouseButtonMask
import com.btremote.app.data.AppPreferences

enum class TrackpadGesture {
    TWO_FINGER_PINCH_IN,
    TWO_FINGER_PINCH_OUT,
    THREE_FINGER_TAP,
    THREE_FINGER_SWIPE_UP,
    THREE_FINGER_SWIPE_DOWN,
    THREE_FINGER_SWIPE_LEFT,
    THREE_FINGER_SWIPE_RIGHT,
    FOUR_FINGER_TAP,
    FOUR_FINGER_SWIPE_UP,
    FOUR_FINGER_SWIPE_DOWN,
    FOUR_FINGER_SWIPE_LEFT,
    FOUR_FINGER_SWIPE_RIGHT,
    FOUR_FINGER_PINCH_IN,
    FOUR_FINGER_SPREAD_OUT
}

sealed class GestureHidAction {
    data class KeyCombo(val keyCode: HidKeyCode, val modifiers: Int, val label: String) : GestureHidAction()
    data class MouseClick(val button: MouseButtonMask, val label: String) : GestureHidAction()
}

/**
 * Maps multi-finger trackpad gestures (Mac 3-finger / 4-finger, Pinch, Windows, Linux, Steam Deck)
 * to concrete Bluetooth HID reports based on active OS and user preferences.
 */
object TrackpadGestureMapper {

    fun normalizeOs(targetOs: String): String = when (targetOs.lowercase()) {
        "win", "windows" -> "windows"
        "deck", "steamdeck" -> "steamdeck"
        "linux" -> "linux"
        "mac" -> "mac"
        else -> "mac" // "auto" defaults to Mac trackpad semantics (works on Mac & iPad)
    }

    fun resolve(
        gesture: TrackpadGesture,
        targetOs: String,
        prefs: AppPreferences
    ): GestureHidAction? {
        val os = normalizeOs(targetOs)
        return when (gesture) {
            TrackpadGesture.TWO_FINGER_PINCH_OUT -> {
                if (!prefs.pinchToZoomEnabled) return null
                val mod = if (os == "mac") MODIFIER_LEFT_GUI else MODIFIER_LEFT_CTRL
                GestureHidAction.KeyCombo(HidKeyCode.EQUAL, mod, "Zoom In")
            }

            TrackpadGesture.TWO_FINGER_PINCH_IN -> {
                if (!prefs.pinchToZoomEnabled) return null
                val mod = if (os == "mac") MODIFIER_LEFT_GUI else MODIFIER_LEFT_CTRL
                GestureHidAction.KeyCombo(HidKeyCode.MINUS, mod, "Zoom Out")
            }

            TrackpadGesture.THREE_FINGER_TAP -> {
                if (!prefs.multiFingerGesturesEnabled) return null
                when (prefs.threeFingerTapAction) {
                    "disabled" -> null
                    "lookup" -> if (os == "mac") {
                        GestureHidAction.KeyCombo(
                            HidKeyCode.D,
                            MODIFIER_LEFT_CTRL or MODIFIER_LEFT_GUI,
                            "Look Up"
                        )
                    } else {
                        GestureHidAction.MouseClick(MouseButtonMask.MIDDLE, "Middle Click")
                    }
                    "mission_control" -> resolve(TrackpadGesture.THREE_FINGER_SWIPE_UP, os, prefs)
                    else -> GestureHidAction.MouseClick(MouseButtonMask.MIDDLE, "Middle Click")
                }
            }

            TrackpadGesture.THREE_FINGER_SWIPE_UP -> {
                if (!prefs.multiFingerGesturesEnabled) return null
                when (os) {
                    "mac" -> GestureHidAction.KeyCombo(HidKeyCode.UP_ARROW, MODIFIER_LEFT_CTRL, "Mission Control")
                    "windows" -> GestureHidAction.KeyCombo(HidKeyCode.TAB, MODIFIER_LEFT_GUI, "Task View")
                    "steamdeck" -> GestureHidAction.KeyCombo(HidKeyCode.W, MODIFIER_LEFT_GUI, "Overview")
                    else -> GestureHidAction.KeyCombo(HidKeyCode.NONE, MODIFIER_LEFT_GUI, "Activities")
                }
            }

            TrackpadGesture.THREE_FINGER_SWIPE_DOWN -> {
                if (!prefs.multiFingerGesturesEnabled) return null
                when (os) {
                    "mac" -> GestureHidAction.KeyCombo(HidKeyCode.DOWN_ARROW, MODIFIER_LEFT_CTRL, "App Exposé")
                    "windows" -> GestureHidAction.KeyCombo(HidKeyCode.D, MODIFIER_LEFT_GUI, "Show Desktop")
                    "steamdeck" -> GestureHidAction.KeyCombo(HidKeyCode.D, MODIFIER_LEFT_GUI, "Show Desktop")
                    else -> GestureHidAction.KeyCombo(HidKeyCode.D, MODIFIER_LEFT_GUI, "Show Desktop")
                }
            }

            TrackpadGesture.THREE_FINGER_SWIPE_LEFT -> {
                if (!prefs.multiFingerGesturesEnabled) return null
                resolveSpaceSwitch(goNext = prefs.naturalGestureSwipes, os = os)
            }

            TrackpadGesture.THREE_FINGER_SWIPE_RIGHT -> {
                if (!prefs.multiFingerGesturesEnabled) return null
                resolveSpaceSwitch(goNext = !prefs.naturalGestureSwipes, os = os)
            }

            TrackpadGesture.FOUR_FINGER_TAP -> {
                if (!prefs.multiFingerGesturesEnabled) return null
                when (prefs.fourFingerTapAction) {
                    "disabled" -> null
                    "screenshot" -> when (os) {
                        "mac" -> GestureHidAction.KeyCombo(
                            HidKeyCode.NUM_4,
                            MODIFIER_LEFT_GUI or MODIFIER_LEFT_SHIFT,
                            "Screenshot"
                        )
                        "windows" -> GestureHidAction.KeyCombo(
                            HidKeyCode.S,
                            MODIFIER_LEFT_GUI or MODIFIER_LEFT_SHIFT,
                            "Snip Screen"
                        )
                        "steamdeck" -> GestureHidAction.KeyCombo(HidKeyCode.F12, 0, "Steam Screenshot")
                        else -> GestureHidAction.KeyCombo(HidKeyCode.PRINT_SCREEN, 0, "Screenshot")
                    }
                    "show_desktop" -> resolveShowDesktop(os)
                    else -> when (os) { // "spotlight"
                        "mac" -> GestureHidAction.KeyCombo(HidKeyCode.SPACE, MODIFIER_LEFT_GUI, "Spotlight")
                        "windows" -> GestureHidAction.KeyCombo(HidKeyCode.NONE, MODIFIER_LEFT_GUI, "Start Menu")
                        "steamdeck" -> GestureHidAction.KeyCombo(HidKeyCode.NUM_1, MODIFIER_LEFT_CTRL, "Steam Menu")
                        else -> GestureHidAction.KeyCombo(HidKeyCode.NONE, MODIFIER_LEFT_GUI, "App Launcher")
                    }
                }
            }

            TrackpadGesture.FOUR_FINGER_SWIPE_UP -> {
                if (!prefs.multiFingerGesturesEnabled) return null
                when (os) {
                    "mac" -> GestureHidAction.KeyCombo(
                        HidKeyCode.F,
                        MODIFIER_LEFT_CTRL or MODIFIER_LEFT_GUI,
                        "Fullscreen"
                    )
                    "windows" -> GestureHidAction.KeyCombo(HidKeyCode.F11, 0, "Fullscreen")
                    "steamdeck" -> GestureHidAction.KeyCombo(HidKeyCode.NUM_2, MODIFIER_LEFT_CTRL, "Quick Access")
                    else -> GestureHidAction.KeyCombo(HidKeyCode.F11, 0, "Fullscreen")
                }
            }

            TrackpadGesture.FOUR_FINGER_SWIPE_DOWN -> {
                if (!prefs.multiFingerGesturesEnabled) return null
                resolveShowDesktop(os)
            }

            TrackpadGesture.FOUR_FINGER_SWIPE_LEFT -> {
                if (!prefs.multiFingerGesturesEnabled) return null
                resolveFourFingerHorizontal(isLeftSwipe = true, os = os, prefs = prefs)
            }

            TrackpadGesture.FOUR_FINGER_SWIPE_RIGHT -> {
                if (!prefs.multiFingerGesturesEnabled) return null
                resolveFourFingerHorizontal(isLeftSwipe = false, os = os, prefs = prefs)
            }

            TrackpadGesture.FOUR_FINGER_PINCH_IN -> {
                if (!prefs.multiFingerGesturesEnabled) return null
                when (os) {
                    "mac" -> GestureHidAction.KeyCombo(HidKeyCode.SPACE, MODIFIER_LEFT_GUI, "Launchpad / Search")
                    "windows" -> GestureHidAction.KeyCombo(HidKeyCode.NONE, MODIFIER_LEFT_GUI, "Start Menu")
                    "steamdeck" -> GestureHidAction.KeyCombo(HidKeyCode.NUM_1, MODIFIER_LEFT_CTRL, "Steam Menu")
                    else -> GestureHidAction.KeyCombo(HidKeyCode.NONE, MODIFIER_LEFT_GUI, "Applications")
                }
            }

            TrackpadGesture.FOUR_FINGER_SPREAD_OUT -> {
                if (!prefs.multiFingerGesturesEnabled) return null
                resolveShowDesktop(os)
            }
        }
    }

    private fun resolveSpaceSwitch(goNext: Boolean, os: String): GestureHidAction {
        val arrow = if (goNext) HidKeyCode.RIGHT_ARROW else HidKeyCode.LEFT_ARROW
        val label = if (goNext) "Next Space" else "Prev Space"
        return when (os) {
            "mac" -> GestureHidAction.KeyCombo(arrow, MODIFIER_LEFT_CTRL, label)
            "windows" -> GestureHidAction.KeyCombo(
                arrow,
                MODIFIER_LEFT_CTRL or MODIFIER_LEFT_GUI,
                if (goNext) "Next Desktop" else "Prev Desktop"
            )
            else -> GestureHidAction.KeyCombo(
                arrow,
                MODIFIER_LEFT_CTRL or MODIFIER_LEFT_ALT,
                if (goNext) "Next Workspace" else "Prev Workspace"
            )
        }
    }

    private fun resolveShowDesktop(os: String): GestureHidAction = when (os) {
        "mac" -> GestureHidAction.KeyCombo(HidKeyCode.F11, 0, "Show Desktop")
        else -> GestureHidAction.KeyCombo(HidKeyCode.D, MODIFIER_LEFT_GUI, "Show Desktop")
    }

    private fun resolveFourFingerHorizontal(
        isLeftSwipe: Boolean,
        os: String,
        prefs: AppPreferences
    ): GestureHidAction {
        return when (prefs.fourFingerHorizontalAction) {
            "browser_nav" -> when (os) {
                "mac" -> GestureHidAction.KeyCombo(
                    if (isLeftSwipe) HidKeyCode.LEFT_BRACKET else HidKeyCode.RIGHT_BRACKET,
                    MODIFIER_LEFT_GUI,
                    if (isLeftSwipe) "Back" else "Forward"
                )
                else -> GestureHidAction.MouseClick(
                    if (isLeftSwipe) MouseButtonMask.BACK else MouseButtonMask.FORWARD,
                    if (isLeftSwipe) "Back" else "Forward"
                )
            }
            "spaces" -> resolveSpaceSwitch(
                goNext = if (prefs.naturalGestureSwipes) isLeftSwipe else !isLeftSwipe,
                os = os
            )
            else -> { // "app_switch"
                val baseMod = if (os == "mac") MODIFIER_LEFT_GUI else MODIFIER_LEFT_ALT
                val forward = if (prefs.naturalGestureSwipes) isLeftSwipe else !isLeftSwipe
                val mods = if (forward) baseMod else (baseMod or MODIFIER_LEFT_SHIFT)
                GestureHidAction.KeyCombo(
                    HidKeyCode.TAB,
                    mods,
                    if (forward) "Next App" else "Prev App"
                )
            }
        }
    }
}
