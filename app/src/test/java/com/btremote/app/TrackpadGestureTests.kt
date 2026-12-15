package com.btremote.app

import com.btremote.app.bluetooth.HidKeyCode
import com.btremote.app.bluetooth.MODIFIER_LEFT_ALT
import com.btremote.app.bluetooth.MODIFIER_LEFT_CTRL
import com.btremote.app.bluetooth.MODIFIER_LEFT_GUI
import com.btremote.app.bluetooth.MODIFIER_LEFT_SHIFT
import com.btremote.app.bluetooth.MouseButtonMask
import com.btremote.app.data.AppPreferences
import com.btremote.app.ui.screens.touchpad.GestureHidAction
import com.btremote.app.ui.screens.touchpad.TrackpadGesture
import com.btremote.app.ui.screens.touchpad.TrackpadGestureMapper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TrackpadGestureTests {

    private val defaultPrefs = AppPreferences.DEFAULT

    @Test
    fun macThreeFingerUpTriggersMissionControl() {
        val action = TrackpadGestureMapper.resolve(
            TrackpadGesture.THREE_FINGER_SWIPE_UP, "mac", defaultPrefs
        ) as GestureHidAction.KeyCombo
        assertEquals(HidKeyCode.UP_ARROW, action.keyCode)
        assertEquals(MODIFIER_LEFT_CTRL, action.modifiers)
        assertEquals("Mission Control", action.label)
    }

    @Test
    fun macThreeFingerDownTriggersAppExpose() {
        val action = TrackpadGestureMapper.resolve(
            TrackpadGesture.THREE_FINGER_SWIPE_DOWN, "mac", defaultPrefs
        ) as GestureHidAction.KeyCombo
        assertEquals(HidKeyCode.DOWN_ARROW, action.keyCode)
        assertEquals(MODIFIER_LEFT_CTRL, action.modifiers)
        assertEquals("App Exposé", action.label)
    }

    @Test
    fun macThreeFingerHorizontalRespectsNaturalSwipeSetting() {
        val naturalLeft = TrackpadGestureMapper.resolve(
            TrackpadGesture.THREE_FINGER_SWIPE_LEFT, "mac", defaultPrefs.copy(naturalGestureSwipes = true)
        ) as GestureHidAction.KeyCombo
        assertEquals(HidKeyCode.RIGHT_ARROW, naturalLeft.keyCode)
        assertEquals(MODIFIER_LEFT_CTRL, naturalLeft.modifiers)

        val classicLeft = TrackpadGestureMapper.resolve(
            TrackpadGesture.THREE_FINGER_SWIPE_LEFT, "mac", defaultPrefs.copy(naturalGestureSwipes = false)
        ) as GestureHidAction.KeyCombo
        assertEquals(HidKeyCode.LEFT_ARROW, classicLeft.keyCode)
        assertEquals(MODIFIER_LEFT_CTRL, classicLeft.modifiers)
    }

    @Test
    fun macFourFingerTapSupportsSpotlightAndScreenshot() {
        val spotlight = TrackpadGestureMapper.resolve(
            TrackpadGesture.FOUR_FINGER_TAP, "mac", defaultPrefs.copy(fourFingerTapAction = "spotlight")
        ) as GestureHidAction.KeyCombo
        assertEquals(HidKeyCode.SPACE, spotlight.keyCode)
        assertEquals(MODIFIER_LEFT_GUI, spotlight.modifiers)

        val shot = TrackpadGestureMapper.resolve(
            TrackpadGesture.FOUR_FINGER_TAP, "mac", defaultPrefs.copy(fourFingerTapAction = "screenshot")
        ) as GestureHidAction.KeyCombo
        assertEquals(HidKeyCode.NUM_4, shot.keyCode)
        assertEquals(MODIFIER_LEFT_GUI or MODIFIER_LEFT_SHIFT, shot.modifiers)
    }

    @Test
    fun macFourFingerPinchAndSpreadMapToLaunchpadAndDesktop() {
        val pinch = TrackpadGestureMapper.resolve(
            TrackpadGesture.FOUR_FINGER_PINCH_IN, "mac", defaultPrefs
        ) as GestureHidAction.KeyCombo
        assertEquals(HidKeyCode.SPACE, pinch.keyCode)
        assertEquals(MODIFIER_LEFT_GUI, pinch.modifiers)

        val spread = TrackpadGestureMapper.resolve(
            TrackpadGesture.FOUR_FINGER_SPREAD_OUT, "mac", defaultPrefs
        ) as GestureHidAction.KeyCombo
        assertEquals(HidKeyCode.F11, spread.keyCode)
        assertEquals(0, spread.modifiers)
    }

    @Test
    fun twoFingerPinchZoomsPerOs() {
        val macZoomIn = TrackpadGestureMapper.resolve(
            TrackpadGesture.TWO_FINGER_PINCH_OUT, "mac", defaultPrefs
        ) as GestureHidAction.KeyCombo
        assertEquals(HidKeyCode.EQUAL, macZoomIn.keyCode)
        assertEquals(MODIFIER_LEFT_GUI, macZoomIn.modifiers)

        val deckZoomOut = TrackpadGestureMapper.resolve(
            TrackpadGesture.TWO_FINGER_PINCH_IN, "steamdeck", defaultPrefs
        ) as GestureHidAction.KeyCombo
        assertEquals(HidKeyCode.MINUS, deckZoomOut.keyCode)
        assertEquals(MODIFIER_LEFT_CTRL, deckZoomOut.modifiers)
    }

    @Test
    fun steamDeckGesturesMapToSteamAndKdeShortcuts() {
        val steamMenu = TrackpadGestureMapper.resolve(
            TrackpadGesture.FOUR_FINGER_TAP, "steamdeck", defaultPrefs
        ) as GestureHidAction.KeyCombo
        assertEquals(HidKeyCode.NUM_1, steamMenu.keyCode)
        assertEquals(MODIFIER_LEFT_CTRL, steamMenu.modifiers)
        assertEquals("Steam Menu", steamMenu.label)

        val qam = TrackpadGestureMapper.resolve(
            TrackpadGesture.FOUR_FINGER_SWIPE_UP, "steamdeck", defaultPrefs
        ) as GestureHidAction.KeyCombo
        assertEquals(HidKeyCode.NUM_2, qam.keyCode)
        assertEquals(MODIFIER_LEFT_CTRL, qam.modifiers)

        val overview = TrackpadGestureMapper.resolve(
            TrackpadGesture.THREE_FINGER_SWIPE_UP, "steamdeck", defaultPrefs
        ) as GestureHidAction.KeyCombo
        assertEquals(HidKeyCode.W, overview.keyCode)
        assertEquals(MODIFIER_LEFT_GUI, overview.modifiers)
    }

    @Test
    fun fourFingerBrowserNavUsesCmdBracketsOnMacAndMouseButtonsOnWindows() {
        val macBack = TrackpadGestureMapper.resolve(
            TrackpadGesture.FOUR_FINGER_SWIPE_LEFT,
            "mac",
            defaultPrefs.copy(fourFingerHorizontalAction = "browser_nav")
        ) as GestureHidAction.KeyCombo
        assertEquals(HidKeyCode.LEFT_BRACKET, macBack.keyCode)
        assertEquals(MODIFIER_LEFT_GUI, macBack.modifiers)

        val winForward = TrackpadGestureMapper.resolve(
            TrackpadGesture.FOUR_FINGER_SWIPE_RIGHT,
            "windows",
            defaultPrefs.copy(fourFingerHorizontalAction = "browser_nav")
        ) as GestureHidAction.MouseClick
        assertEquals(MouseButtonMask.FORWARD, winForward.button)
    }

    @Test
    fun disabledMultiFingerGesturesReturnNull() {
        val disabledPrefs = defaultPrefs.copy(multiFingerGesturesEnabled = false, pinchToZoomEnabled = false)
        assertNull(TrackpadGestureMapper.resolve(TrackpadGesture.THREE_FINGER_SWIPE_UP, "mac", disabledPrefs))
        assertNull(TrackpadGestureMapper.resolve(TrackpadGesture.FOUR_FINGER_TAP, "mac", disabledPrefs))
        assertNull(TrackpadGestureMapper.resolve(TrackpadGesture.TWO_FINGER_PINCH_OUT, "mac", disabledPrefs))
    }

    @Test
    fun threeFingerTapMiddleClickAndLookUp() {
        val mid = TrackpadGestureMapper.resolve(
            TrackpadGesture.THREE_FINGER_TAP, "mac", defaultPrefs.copy(threeFingerTapAction = "middle_click")
        ) as GestureHidAction.MouseClick
        assertEquals(MouseButtonMask.MIDDLE, mid.button)

        val lookup = TrackpadGestureMapper.resolve(
            TrackpadGesture.THREE_FINGER_TAP, "mac", defaultPrefs.copy(threeFingerTapAction = "lookup")
        ) as GestureHidAction.KeyCombo
        assertEquals(HidKeyCode.D, lookup.keyCode)
        assertTrue((lookup.modifiers and MODIFIER_LEFT_CTRL) != 0)
        assertTrue((lookup.modifiers and MODIFIER_LEFT_GUI) != 0)

        val winFallback = TrackpadGestureMapper.resolve(
            TrackpadGesture.THREE_FINGER_TAP, "windows", defaultPrefs.copy(threeFingerTapAction = "lookup")
        )
        assertTrue(winFallback is GestureHidAction.MouseClick)
    }

    @Test
    fun windowsFourFingerHorizontalDefaultsToAltTab() {
        val next = TrackpadGestureMapper.resolve(
            TrackpadGesture.FOUR_FINGER_SWIPE_LEFT, "windows", defaultPrefs
        ) as GestureHidAction.KeyCombo
        assertEquals(HidKeyCode.TAB, next.keyCode)
        assertEquals(MODIFIER_LEFT_ALT, next.modifiers)
    }
}
