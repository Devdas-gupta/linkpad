package com.btremote.app.bluetooth

import android.view.KeyEvent

/**
 * Translates Android physical/hardware [KeyEvent] codes and modifier flags into
 * USB HID Boot Keyboard scancodes and modifier bitmasks for Direct Input Mode.
 */
object DirectInputKeyMapper {

    data class MappedKey(val keyCode: HidKeyCode, val modifiers: Int)

    fun mapKey(androidKeyCode: Int, metaState: Int): MappedKey? {
        // Never hijack Android system navigation/volume hardware buttons here
        val hidKey = when (androidKeyCode) {
            in KeyEvent.KEYCODE_A..KeyEvent.KEYCODE_Z ->
                HidKeyCode.entries[HidKeyCode.A.ordinal + (androidKeyCode - KeyEvent.KEYCODE_A)]

            in KeyEvent.KEYCODE_1..KeyEvent.KEYCODE_9 ->
                HidKeyCode.entries[HidKeyCode.NUM_1.ordinal + (androidKeyCode - KeyEvent.KEYCODE_1)]

            KeyEvent.KEYCODE_0 -> HidKeyCode.NUM_0
            KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER -> HidKeyCode.ENTER
            KeyEvent.KEYCODE_ESCAPE -> HidKeyCode.ESCAPE
            KeyEvent.KEYCODE_DEL -> HidKeyCode.BACKSPACE
            KeyEvent.KEYCODE_FORWARD_DEL -> HidKeyCode.DELETE
            KeyEvent.KEYCODE_TAB -> HidKeyCode.TAB
            KeyEvent.KEYCODE_SPACE -> HidKeyCode.SPACE
            KeyEvent.KEYCODE_MINUS -> HidKeyCode.MINUS
            KeyEvent.KEYCODE_EQUALS -> HidKeyCode.EQUAL
            KeyEvent.KEYCODE_LEFT_BRACKET -> HidKeyCode.LEFT_BRACKET
            KeyEvent.KEYCODE_RIGHT_BRACKET -> HidKeyCode.RIGHT_BRACKET
            KeyEvent.KEYCODE_BACKSLASH -> HidKeyCode.BACKSLASH
            KeyEvent.KEYCODE_SEMICOLON -> HidKeyCode.SEMICOLON
            KeyEvent.KEYCODE_APOSTROPHE -> HidKeyCode.QUOTE
            KeyEvent.KEYCODE_GRAVE -> HidKeyCode.GRAVE
            KeyEvent.KEYCODE_COMMA -> HidKeyCode.COMMA
            KeyEvent.KEYCODE_PERIOD -> HidKeyCode.PERIOD
            KeyEvent.KEYCODE_SLASH -> HidKeyCode.SLASH
            KeyEvent.KEYCODE_CAPS_LOCK -> HidKeyCode.CAPS_LOCK
            in KeyEvent.KEYCODE_F1..KeyEvent.KEYCODE_F12 ->
                HidKeyCode.entries[HidKeyCode.F1.ordinal + (androidKeyCode - KeyEvent.KEYCODE_F1)]
            KeyEvent.KEYCODE_SYSRQ -> HidKeyCode.PRINT_SCREEN
            KeyEvent.KEYCODE_SCROLL_LOCK -> HidKeyCode.SCROLL_LOCK
            KeyEvent.KEYCODE_BREAK -> HidKeyCode.PAUSE
            KeyEvent.KEYCODE_INSERT -> HidKeyCode.INSERT
            KeyEvent.KEYCODE_MOVE_HOME -> HidKeyCode.HOME
            KeyEvent.KEYCODE_PAGE_UP -> HidKeyCode.PAGE_UP
            KeyEvent.KEYCODE_MOVE_END -> HidKeyCode.END
            KeyEvent.KEYCODE_PAGE_DOWN -> HidKeyCode.PAGE_DOWN
            KeyEvent.KEYCODE_DPAD_RIGHT -> HidKeyCode.RIGHT_ARROW
            KeyEvent.KEYCODE_DPAD_LEFT -> HidKeyCode.LEFT_ARROW
            KeyEvent.KEYCODE_DPAD_DOWN -> HidKeyCode.DOWN_ARROW
            KeyEvent.KEYCODE_DPAD_UP -> HidKeyCode.UP_ARROW
            else -> null
        }

        val mods = mapModifiers(metaState)
        // Allow pure modifier key presses (Ctrl / Shift / Alt / Meta) too
        val pureMod = when (androidKeyCode) {
            KeyEvent.KEYCODE_CTRL_LEFT -> MODIFIER_LEFT_CTRL
            KeyEvent.KEYCODE_CTRL_RIGHT -> MODIFIER_RIGHT_CTRL
            KeyEvent.KEYCODE_SHIFT_LEFT -> MODIFIER_LEFT_SHIFT
            KeyEvent.KEYCODE_SHIFT_RIGHT -> MODIFIER_RIGHT_SHIFT
            KeyEvent.KEYCODE_ALT_LEFT -> MODIFIER_LEFT_ALT
            KeyEvent.KEYCODE_ALT_RIGHT -> MODIFIER_RIGHT_ALT
            KeyEvent.KEYCODE_META_LEFT -> MODIFIER_LEFT_GUI
            KeyEvent.KEYCODE_META_RIGHT -> MODIFIER_RIGHT_GUI
            else -> 0
        }

        return when {
            hidKey != null -> MappedKey(hidKey, mods)
            pureMod != 0 -> MappedKey(HidKeyCode.NONE, mods or pureMod)
            else -> null
        }
    }

    fun mapModifiers(metaState: Int): Int {
        var mod = 0
        if (metaState and KeyEvent.META_CTRL_LEFT_ON != 0) mod = mod or MODIFIER_LEFT_CTRL
        if (metaState and KeyEvent.META_CTRL_RIGHT_ON != 0) mod = mod or MODIFIER_RIGHT_CTRL
        if ((metaState and KeyEvent.META_CTRL_ON != 0) && (mod and (MODIFIER_LEFT_CTRL or MODIFIER_RIGHT_CTRL) == 0)) {
            mod = mod or MODIFIER_LEFT_CTRL
        }
        if (metaState and KeyEvent.META_SHIFT_LEFT_ON != 0) mod = mod or MODIFIER_LEFT_SHIFT
        if (metaState and KeyEvent.META_SHIFT_RIGHT_ON != 0) mod = mod or MODIFIER_RIGHT_SHIFT
        if ((metaState and KeyEvent.META_SHIFT_ON != 0) && (mod and (MODIFIER_LEFT_SHIFT or MODIFIER_RIGHT_SHIFT) == 0)) {
            mod = mod or MODIFIER_LEFT_SHIFT
        }
        if (metaState and KeyEvent.META_ALT_LEFT_ON != 0) mod = mod or MODIFIER_LEFT_ALT
        if (metaState and KeyEvent.META_ALT_RIGHT_ON != 0) mod = mod or MODIFIER_RIGHT_ALT
        if ((metaState and KeyEvent.META_ALT_ON != 0) && (mod and (MODIFIER_LEFT_ALT or MODIFIER_RIGHT_ALT) == 0)) {
            mod = mod or MODIFIER_LEFT_ALT
        }
        if (metaState and KeyEvent.META_META_LEFT_ON != 0) mod = mod or MODIFIER_LEFT_GUI
        if (metaState and KeyEvent.META_META_RIGHT_ON != 0) mod = mod or MODIFIER_RIGHT_GUI
        if ((metaState and KeyEvent.META_META_ON != 0) && (mod and (MODIFIER_LEFT_GUI or MODIFIER_RIGHT_GUI) == 0)) {
            mod = mod or MODIFIER_LEFT_GUI
        }
        return mod
    }
}
