package com.example

import com.example.ui.editor.ColorFormatMode
import com.example.ui.editor.ColorFormats
import com.example.ui.editor.RgbaColor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class ColorFormatsTest {

    @Test
    fun parsesShortAndFullHex() {
        assertEquals(RgbaColor(255, 255, 255, 1f), ColorFormats.parseHex("#fff"))
        assertEquals(RgbaColor(10, 132, 255, 1f), ColorFormats.parseHex("#0A84FF"))
        val withAlpha = ColorFormats.parseHex("#FF000080")
        assertNotNull(withAlpha)
        assertEquals(255, withAlpha!!.red)
        assertEquals(0, withAlpha.green)
        assertEquals(0, withAlpha.blue)
        assertEquals(0.50f, withAlpha.alpha, 0.01f)
    }

    @Test
    fun rejectsInvalidHex() {
        assertNull(ColorFormats.parseHex("#12"))
        assertNull(ColorFormats.parseHex("#GGGGGG"))
        assertNull(ColorFormats.parseHex(""))
    }

    @Test
    fun formatsHexRgbAndHslWithAndWithoutAlpha() {
        val opaque = RgbaColor(10, 132, 255, 1f)
        assertEquals("#0A84FF", ColorFormats.format(opaque, ColorFormatMode.HEX))
        assertEquals("rgb(10, 132, 255)", ColorFormats.format(opaque, ColorFormatMode.RGB))
        assertEquals("hsl(210, 100%, 52%)", ColorFormats.format(opaque, ColorFormatMode.HSL))

        val semi = RgbaColor(10, 132, 255, 0.5f)
        assertEquals("#0A84FF80", ColorFormats.format(semi, ColorFormatMode.HEX))
        assertEquals("rgba(10, 132, 255, 0.5)", ColorFormats.format(semi, ColorFormatMode.RGB))
        assertEquals("hsla(210, 100%, 52%, 0.5)", ColorFormats.format(semi, ColorFormatMode.HSL))
    }

    @Test
    fun roundTripsHslAndRgba() {
        val orig = RgbaColor(16, 185, 129, 1f)
        val hsl = ColorFormats.rgbaToHsl(orig)
        val back = ColorFormats.hslToRgba(hsl)
        assertEquals(orig.red, back.red)
        assertEquals(orig.green, back.green)
        assertEquals(orig.blue, back.blue)
    }

    @Test
    fun parsesRgbHslAndAny() {
        assertEquals(RgbaColor(10, 132, 255, 1f), ColorFormats.parseRgb("rgb(10, 132, 255)"))
        assertEquals(RgbaColor(255, 0, 0, 0.5f), ColorFormats.parseRgb("rgba(255, 0, 0, 0.5)"))
        val hslRed = ColorFormats.parseHsl("hsl(0, 100%, 50%)")
        assertNotNull(hslRed)
        assertEquals(255, hslRed!!.red)
        assertEquals(0, hslRed.green)
        assertEquals(0, hslRed.blue)

        assertEquals(RgbaColor(10, 132, 255, 1f), ColorFormats.parseAny("#0A84FF"))
        assertEquals(RgbaColor(10, 132, 255, 1f), ColorFormats.parseAny("rgb(10, 132, 255)"))
        assertNotNull(ColorFormats.parseAny("hsla(120, 100%, 50%, 0.4)"))
    }

    @Test
    fun detectsColorUnderOrNearCursor() {
        val line = "background: linear-gradient(#ff0000, rgb(0, 0, 255));"
        assertEquals(RgbaColor(255, 0, 0, 1f), ColorFormats.detectColorInLine(line, line.indexOf("#ff0000") + 2))
        assertEquals(RgbaColor(0, 0, 255, 1f), ColorFormats.detectColorInLine(line, line.indexOf("rgb(") + 4))
        assertEquals(RgbaColor(255, 0, 0, 1f), ColorFormats.detectColorInLine(line, 0))
        assertNull(ColorFormats.detectColorInLine("display: flex;", 5))
    }

    @Test
    fun detectColorTokenReturnsExactRangeAndFormatMode() {
        val line = "color: hsla(210, 100%, 50%, 0.8); background: #0A84FF;"
        val hslTok = ColorFormats.detectColorTokenInLine(line, line.indexOf("hsla(") + 5)
        assertNotNull(hslTok)
        assertEquals(ColorFormatMode.HSL, hslTok!!.formatMode)
        assertEquals("hsla(210, 100%, 50%, 0.8)", line.substring(hslTok.startCol, hslTok.endColExclusive))

        val hexTok = ColorFormats.detectColorTokenInLine(line, line.indexOf("#0A84FF") + 2)
        assertNotNull(hexTok)
        assertEquals(ColorFormatMode.HEX, hexTok!!.formatMode)
        assertEquals("#0A84FF", line.substring(hexTok.startCol, hexTok.endColExclusive))
    }
}
