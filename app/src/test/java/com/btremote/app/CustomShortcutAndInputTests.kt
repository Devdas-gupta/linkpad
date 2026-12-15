package com.btremote.app

import com.btremote.app.bluetooth.DirectInputKeyMapper
import com.btremote.app.bluetooth.HidKeyCode
import com.btremote.app.bluetooth.MODIFIER_LEFT_CTRL
import com.btremote.app.bluetooth.MODIFIER_LEFT_GUI
import com.btremote.app.bluetooth.MODIFIER_LEFT_SHIFT
import com.btremote.app.data.CustomShortcut
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class CustomShortcutAndInputTests {

    @Test
    fun customShortcutRoundTripsWithDelimitersInLabel() {
        val original = listOf(
            CustomShortcut("id-1", "Copy | Paste; Pro%", "mac", MODIFIER_LEFT_GUI, HidKeyCode.C.code.toInt() and 0xFF),
            CustomShortcut("id-2", "Steam QAM", "deck", MODIFIER_LEFT_CTRL, HidKeyCode.NUM_2.code.toInt() and 0xFF)
        )
        val encoded = CustomShortcut.encodeList(original)
        val decoded = CustomShortcut.decodeList(encoded)
        assertEquals(original, decoded)
    }

    @Test
    fun directInputMapsLettersDigitsModifiersAndFunctionKeys() {
        val cmdC = DirectInputKeyMapper.mapKey(android.view.KeyEvent.KEYCODE_C, android.view.KeyEvent.META_META_ON)
        assertNotNull(cmdC)
        assertEquals(HidKeyCode.C, cmdC!!.keyCode)
        assertEquals(MODIFIER_LEFT_GUI, cmdC.modifiers)

        val shiftF12 = DirectInputKeyMapper.mapKey(android.view.KeyEvent.KEYCODE_F12, android.view.KeyEvent.META_SHIFT_LEFT_ON)
        assertNotNull(shiftF12)
        assertEquals(HidKeyCode.F12, shiftF12!!.keyCode)
        assertEquals(MODIFIER_LEFT_SHIFT, shiftF12.modifiers)

        val pureCtrl = DirectInputKeyMapper.mapKey(android.view.KeyEvent.KEYCODE_CTRL_LEFT, 0)
        assertNotNull(pureCtrl)
        assertEquals(HidKeyCode.NONE, pureCtrl!!.keyCode)
        assertEquals(MODIFIER_LEFT_CTRL, pureCtrl.modifiers)

        assertNull(DirectInputKeyMapper.mapKey(android.view.KeyEvent.KEYCODE_UNKNOWN, 0))
    }
}
