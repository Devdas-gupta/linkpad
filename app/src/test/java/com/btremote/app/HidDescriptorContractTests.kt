package com.btremote.app

import com.btremote.app.bluetooth.ConsumerUsage
import com.btremote.app.bluetooth.HidDescriptors
import com.btremote.app.bluetooth.HidKeyCode
import com.btremote.app.bluetooth.MouseButtonMask
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Guards the HID report-size contract.
 *
 * `HidService.onGetReport` must reply with exactly the payload size the descriptor
 * declares, and `HidReportSender` must build payloads of that same size. A mismatch
 * does not throw — Windows 11 and several smart TVs just silently refuse to enumerate
 * the device during pairing, which is near-impossible to debug from the phone side.
 *
 * Rather than hardcoding a copy of the expected bytes (which would only restate the
 * descriptor), these tests walk the descriptor the way a host parser does and derive
 * each report's payload size from its Report Size / Report Count items. Editing the
 * descriptor without updating the sender and service size table breaks these tests.
 */
class HidDescriptorContractTests {

    /** Total INPUT payload bytes per Report ID, derived by parsing the descriptor. */
    private fun inputPayloadSizes(descriptor: ByteArray): Map<Int, Int> =
        payloadSizes(descriptor, mainTag = TAG_INPUT)

    /** Total OUTPUT payload bytes per Report ID (host → device, e.g. keyboard LEDs). */
    private fun outputPayloadSizes(descriptor: ByteArray): Map<Int, Int> =
        payloadSizes(descriptor, mainTag = TAG_OUTPUT)

    private fun payloadSizes(descriptor: ByteArray, mainTag: Int): Map<Int, Int> {
        val bitsPerReport = mutableMapOf<Int, Int>()
        var reportSize = 0
        var reportCount = 0
        var reportId = 0
        var i = 0

        while (i < descriptor.size) {
            val prefix = descriptor[i].toInt() and 0xFF
            // Short-item prefix: bits 0-1 size, bits 2-3 type, bits 4-7 tag.
            val rawSize = prefix and 0x03
            val dataLen = if (rawSize == 3) 4 else rawSize
            val type = (prefix shr 2) and 0x03
            val tag = (prefix shr 4) and 0x0F

            var data = 0
            for (b in 0 until dataLen) {
                data = data or ((descriptor[i + 1 + b].toInt() and 0xFF) shl (8 * b))
            }

            when (type) {
                TYPE_GLOBAL -> when (tag) {
                    TAG_REPORT_SIZE -> reportSize = data
                    TAG_REPORT_COUNT -> reportCount = data
                    TAG_REPORT_ID -> reportId = data
                }
                TYPE_MAIN -> if (tag == mainTag) {
                    bitsPerReport[reportId] =
                        (bitsPerReport[reportId] ?: 0) + reportSize * reportCount
                }
            }
            i += 1 + dataLen
        }

        return bitsPerReport.mapValues { (id, bits) ->
            assertEquals("Report $id is not byte-aligned ($bits bits)", 0, bits % 8)
            bits / 8
        }
    }

    @Test
    fun descriptorParsesCleanly() {
        // A malformed item length would run the cursor past the end of the array.
        val sizes = inputPayloadSizes(HidDescriptors.COMBINED_DESCRIPTOR)
        assertTrue("Descriptor declared no input reports", sizes.isNotEmpty())
    }

    @Test
    fun keyboardInputReportIsEightBytes() {
        val sizes = inputPayloadSizes(HidDescriptors.COMBINED_DESCRIPTOR)
        // Boot keyboard: [modifiers, reserved, k1..k6]
        assertEquals(8, sizes[HidDescriptors.REPORT_ID_KEYBOARD.toInt()])
    }

    @Test
    fun mouseInputReportIsFiveBytes() {
        val sizes = inputPayloadSizes(HidDescriptors.COMBINED_DESCRIPTOR)
        // [buttons(5 bits + 3 pad), dx, dy, wheel, acPan] — acPan is the 5th byte.
        // HidService.onGetReport must return a 5-byte buffer to match.
        assertEquals(5, sizes[HidDescriptors.REPORT_ID_MOUSE.toInt()])
    }

    @Test
    fun consumerInputReportIsTwoBytes() {
        val sizes = inputPayloadSizes(HidDescriptors.COMBINED_DESCRIPTOR)
        // 12-bit usage + 4-bit padding.
        assertEquals(2, sizes[HidDescriptors.REPORT_ID_CONSUMER.toInt()])
    }

    @Test
    fun keyboardIsFirstReportInDescriptor() {
        // Hosts bind the primary HID role to the first Report ID collection, so the
        // keyboard must come before the mouse or the host may treat this as a mouse.
        val d = HidDescriptors.COMBINED_DESCRIPTOR
        val firstReportIdIndex = d.indices.first { i ->
            (d[i].toInt() and 0xFF) == 0x85
        }
        assertEquals(
            HidDescriptors.REPORT_ID_KEYBOARD,
            d[firstReportIdIndex + 1]
        )
    }

    @Test
    fun keyboardDeclaresLedOutputReport() {
        // The LED output report is what makes hosts treat this as a real keyboard.
        val out = outputPayloadSizes(HidDescriptors.COMBINED_DESCRIPTOR)
        assertEquals(1, out[HidDescriptors.REPORT_ID_KEYBOARD.toInt()])
    }

    @Test
    fun subclassIsComboKeyboardAndPointing() {
        // 0x80 (mouse-only) makes hosts ignore keyboard reports entirely.
        assertEquals(0xC0, HidDescriptors.SUBCLASS.toInt() and 0xFF)
    }

    @Test
    fun consumerUsagesFitTwelveBitField() {
        // The consumer report declares a 12-bit usage; anything larger is truncated
        // on the wire and the host acts on the wrong key.
        ConsumerUsage.values().forEach { usage ->
            assertTrue(
                "${usage.name} (0x${usage.code.toString(16)}) exceeds 12 bits",
                usage.code in 0..0x0FFF
            )
        }
    }

    @Test
    fun mouseButtonMasksFitFiveBitField() {
        // Descriptor declares 5 button bits; a 6th would land in the padding bits.
        MouseButtonMask.values().forEach { button ->
            assertTrue(
                "${button.name} (0x${button.mask.toString(16)}) exceeds 5 button bits",
                button.mask in 1..0x1F
            )
        }
    }

    @Test
    fun keyCodesFitSingleByte() {
        HidKeyCode.values().forEach { key ->
            val code = key.code.toInt() and 0xFF
            assertTrue("${key.name} out of range", code in 0..0xFF)
        }
    }

    @Test
    fun fromCharResolvesDigits() {
        val (key, modifier) = HidKeyCode.fromChar('7')!!
        assertEquals(HidKeyCode.NUM_7, key)
        assertEquals(0, modifier)
    }

    @Test
    fun fromCharResolvesSpaceAndNewline() {
        assertEquals(HidKeyCode.SPACE, HidKeyCode.fromChar(' ')!!.first)
        assertEquals(HidKeyCode.ENTER, HidKeyCode.fromChar('\n')!!.first)
    }

    @Test
    fun fromCharAppliesShiftForShiftedSymbols() {
        // '?' is Shift+'/' on US QWERTY — same scancode, different modifier.
        val slash = HidKeyCode.fromChar('/')!!
        val question = HidKeyCode.fromChar('?')!!
        assertEquals(slash.first, question.first)
        assertEquals(0, slash.second)
        assertTrue("'?' must carry a shift modifier", question.second != 0)
    }

    @Test
    fun fromCharRejectsUnmappableCharacters() {
        // Non-US-QWERTY glyphs have no scancode; the sender relies on null to skip
        // them rather than emitting a wrong key on the host.
        assertNull(HidKeyCode.fromChar('é'))  // é
        assertNull(HidKeyCode.fromChar('中'))  // 中
    }

    @Test
    fun fromCharIsDefinedForEveryPrintableAsciiChar() {
        // Anything typed on the phone's IME in plain ASCII must reach the host.
        val unmapped = (0x20..0x7E)
            .map { it.toChar() }
            .filter { HidKeyCode.fromChar(it) == null }
        assertTrue("Unmapped printable ASCII: $unmapped", unmapped.isEmpty())
    }

    @Test
    fun keyCodesAreUnique() {
        // A duplicated scancode means two different keys collide on the host.
        val byCode = HidKeyCode.values()
            .filter { it != HidKeyCode.NONE }
            .groupBy { it.code }
            .filterValues { it.size > 1 }
        assertTrue("Duplicate scancodes: $byCode", byCode.isEmpty())
    }

    @Test
    fun sdpNameIsSet() {
        assertNotNull(HidDescriptors.SDP_NAME)
        assertTrue(HidDescriptors.SDP_NAME.isNotBlank())
    }

    private companion object {
        const val TYPE_MAIN = 0
        const val TYPE_GLOBAL = 1
        const val TAG_INPUT = 8
        const val TAG_OUTPUT = 9
        const val TAG_REPORT_SIZE = 7
        const val TAG_REPORT_ID = 8
        const val TAG_REPORT_COUNT = 9
    }
}
