package com.example.ui.editor

import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

enum class ColorFormatMode(val label: String) {
    HEX("HEX"),
    RGB("RGB"),
    HSL("HSL")
}

data class RgbaColor(
    val r: Int,
    val g: Int,
    val b: Int,
    val a: Float = 1f
) {
    val red: Int get() = r.coerceIn(0, 255)
    val green: Int get() = g.coerceIn(0, 255)
    val blue: Int get() = b.coerceIn(0, 255)
    val alpha: Float get() = a.coerceIn(0f, 1f)
}

data class HslColor(
    val h: Float, // 0..360
    val s: Float, // 0..100
    val l: Float, // 0..100
    val a: Float = 1f
)

object ColorFormats {

    val PRESET_HEX: List<String> = listOf(
        "#0A84FF", "#2563EB", "#4F46E5", "#7C3AED",
        "#EC4899", "#EF4444", "#F97316", "#F59E0B",
        "#10B981", "#06B6D4", "#0F172A", "#475569",
        "#94A3B8", "#E2E8F0", "#F8FAFC", "#FFFFFF"
    )

    fun format(color: RgbaColor, mode: ColorFormatMode): String = when (mode) {
        ColorFormatMode.HEX -> toHex(color)
        ColorFormatMode.RGB -> toRgbString(color)
        ColorFormatMode.HSL -> toHslString(color)
    }

    fun toHex(color: RgbaColor, includeAlphaWhenOpaque: Boolean = false): String {
        val alphaByte = (color.alpha * 255f).roundToInt().coerceIn(0, 255)
        return if (alphaByte < 255 || includeAlphaWhenOpaque) {
            String.format(Locale.US, "#%02X%02X%02X%02X", color.red, color.green, color.blue, alphaByte)
        } else {
            String.format(Locale.US, "#%02X%02X%02X", color.red, color.green, color.blue)
        }
    }

    fun toRgbString(color: RgbaColor): String {
        return if (color.alpha >= 0.995f) {
            "rgb(${color.red}, ${color.green}, ${color.blue})"
        } else {
            val aStr = formatAlpha(color.alpha)
            "rgba(${color.red}, ${color.green}, ${color.blue}, $aStr)"
        }
    }

    fun toHslString(color: RgbaColor): String {
        val hsl = rgbaToHsl(color)
        val hInt = hsl.h.roundToInt().coerceIn(0, 360)
        val sInt = hsl.s.roundToInt().coerceIn(0, 100)
        val lInt = hsl.l.roundToInt().coerceIn(0, 100)
        return if (color.alpha >= 0.995f) {
            "hsl($hInt, $sInt%, $lInt%)"
        } else {
            val aStr = formatAlpha(color.alpha)
            "hsla($hInt, $sInt%, $lInt%, $aStr)"
        }
    }

    fun parseHex(input: String): RgbaColor? {
        val clean = input.trim().removePrefix("#")
        return when (clean.length) {
            3 -> {
                val r = clean.substring(0, 1).repeat(2).toIntOrNull(16) ?: return null
                val g = clean.substring(1, 2).repeat(2).toIntOrNull(16) ?: return null
                val b = clean.substring(2, 3).repeat(2).toIntOrNull(16) ?: return null
                RgbaColor(r, g, b, 1f)
            }
            4 -> {
                val r = clean.substring(0, 1).repeat(2).toIntOrNull(16) ?: return null
                val g = clean.substring(1, 2).repeat(2).toIntOrNull(16) ?: return null
                val b = clean.substring(2, 3).repeat(2).toIntOrNull(16) ?: return null
                val a = clean.substring(3, 4).repeat(2).toIntOrNull(16) ?: return null
                RgbaColor(r, g, b, a / 255f)
            }
            6 -> {
                val r = clean.substring(0, 2).toIntOrNull(16) ?: return null
                val g = clean.substring(2, 4).toIntOrNull(16) ?: return null
                val b = clean.substring(4, 6).toIntOrNull(16) ?: return null
                RgbaColor(r, g, b, 1f)
            }
            8 -> {
                val r = clean.substring(0, 2).toIntOrNull(16) ?: return null
                val g = clean.substring(2, 4).toIntOrNull(16) ?: return null
                val b = clean.substring(4, 6).toIntOrNull(16) ?: return null
                val a = clean.substring(6, 8).toIntOrNull(16) ?: return null
                RgbaColor(r, g, b, a / 255f)
            }
            else -> null
        }
    }

    fun rgbaToHsl(color: RgbaColor): HslColor {
        val rf = color.red / 255f
        val gf = color.green / 255f
        val bf = color.blue / 255f
        val max = maxOf(rf, gf, bf)
        val min = minOf(rf, gf, bf)
        val delta = max - min
        val l = (max + min) / 2f

        val h: Float
        val s: Float
        if (delta == 0f) {
            h = 0f
            s = 0f
        } else {
            s = if (l > 0.5f) delta / (2f - max - min) else delta / (max + min)
            h = when (max) {
                rf -> 60f * (((gf - bf) / delta) % 6f)
                gf -> 60f * (((bf - rf) / delta) + 2f)
                else -> 60f * (((rf - gf) / delta) + 4f)
            }.let { if (it < 0f) it + 360f else it }
        }
        return HslColor(h.coerceIn(0f, 360f), (s * 100f).coerceIn(0f, 100f), (l * 100f).coerceIn(0f, 100f), color.alpha)
    }

    fun hslToRgba(hsl: HslColor): RgbaColor {
        val h = ((hsl.h % 360f) + 360f) % 360f
        val s = (hsl.s / 100f).coerceIn(0f, 1f)
        val l = (hsl.l / 100f).coerceIn(0f, 1f)
        val c = (1f - abs(2f * l - 1f)) * s
        val x = c * (1f - abs((h / 60f) % 2f - 1f))
        val m = l - c / 2f

        val (r1, g1, b1) = when {
            h < 60f -> Triple(c, x, 0f)
            h < 120f -> Triple(x, c, 0f)
            h < 180f -> Triple(0f, c, x)
            h < 240f -> Triple(0f, x, c)
            h < 300f -> Triple(x, 0f, c)
            else -> Triple(c, 0f, x)
        }
        return RgbaColor(
            r = ((r1 + m) * 255f).roundToInt().coerceIn(0, 255),
            g = ((g1 + m) * 255f).roundToInt().coerceIn(0, 255),
            b = ((b1 + m) * 255f).roundToInt().coerceIn(0, 255),
            a = hsl.a.coerceIn(0f, 1f)
        )
    }

    fun parseRgb(input: String): RgbaColor? {
        val m = Regex("""rgba?\(\s*(\d{1,3})\s*,\s*(\d{1,3})\s*,\s*(\d{1,3})(?:\s*,\s*([0-9.]+))?\s*\)""", RegexOption.IGNORE_CASE)
            .matchEntire(input.trim()) ?: return null
        val r = m.groupValues[1].toIntOrNull()?.coerceIn(0, 255) ?: return null
        val g = m.groupValues[2].toIntOrNull()?.coerceIn(0, 255) ?: return null
        val b = m.groupValues[3].toIntOrNull()?.coerceIn(0, 255) ?: return null
        val a = m.groupValues[4].takeIf { it.isNotEmpty() }?.toFloatOrNull()?.coerceIn(0f, 1f) ?: 1f
        return RgbaColor(r, g, b, a)
    }

    fun parseHsl(input: String): RgbaColor? {
        val m = Regex("""hsla?\(\s*(-?\d+(?:\.\d+)?)\s*,\s*(\d+(?:\.\d+)?)%\s*,\s*(\d+(?:\.\d+)?)%(?:\s*,\s*([0-9.]+))?\s*\)""", RegexOption.IGNORE_CASE)
            .matchEntire(input.trim()) ?: return null
        val h = m.groupValues[1].toFloatOrNull() ?: return null
        val s = m.groupValues[2].toFloatOrNull()?.coerceIn(0f, 100f) ?: return null
        val l = m.groupValues[3].toFloatOrNull()?.coerceIn(0f, 100f) ?: return null
        val a = m.groupValues[4].takeIf { it.isNotEmpty() }?.toFloatOrNull()?.coerceIn(0f, 1f) ?: 1f
        return hslToRgba(HslColor(h, s, l, a))
    }

    fun parseAny(input: String): RgbaColor? {
        val trimmed = input.trim()
        return when {
            trimmed.startsWith("#") -> parseHex(trimmed)
            trimmed.startsWith("rgb", ignoreCase = true) -> parseRgb(trimmed)
            trimmed.startsWith("hsl", ignoreCase = true) -> parseHsl(trimmed)
            else -> parseHex(trimmed)
        }
    }

    private val COLOR_TOKEN_REGEX = Regex(
        """#[0-9a-fA-F]{3,8}\b|rgba?\([^)]+\)|hsla?\([^)]+\)""",
        RegexOption.IGNORE_CASE
    )

    data class DetectedColorToken(
        val raw: String,
        val color: RgbaColor,
        val formatMode: ColorFormatMode,
        val startCol: Int,
        val endColExclusive: Int
    )

    /**
     * Detects a HEX, RGB/RGBA, or HSL/HSLA color token on the given line, preferring
     * the token intersecting or closest to the cursor column (0-based), and returning
     * its exact column span and detected format mode for in-place replacement.
     */
    fun detectColorTokenInLine(line: String, cursorColZeroBased: Int): DetectedColorToken? {
        val matches = COLOR_TOKEN_REGEX.findAll(line).toList()
        if (matches.isEmpty()) return null
        val col = cursorColZeroBased.coerceIn(0, line.length)
        val exact = matches.firstOrNull { col in it.range.first..(it.range.last + 1) }
        val chosen = exact ?: matches.minByOrNull { m ->
            minOf(abs(col - m.range.first), abs(col - (m.range.last + 1)))
        } ?: return null
        val parsed = parseAny(chosen.value) ?: return null
        val mode = when {
            chosen.value.startsWith("rgb", ignoreCase = true) -> ColorFormatMode.RGB
            chosen.value.startsWith("hsl", ignoreCase = true) -> ColorFormatMode.HSL
            else -> ColorFormatMode.HEX
        }
        return DetectedColorToken(
            raw = chosen.value,
            color = parsed,
            formatMode = mode,
            startCol = chosen.range.first,
            endColExclusive = chosen.range.last + 1
        )
    }

    /**
     * Detects a HEX, RGB/RGBA, or HSL/HSLA color token on the given line, preferring
     * the token intersecting or closest to the cursor column (0-based).
     */
    fun detectColorInLine(line: String, cursorColZeroBased: Int): RgbaColor? {
        return detectColorTokenInLine(line, cursorColZeroBased)?.color
    }

    private fun formatAlpha(alpha: Float): String {
        val rounded = (alpha * 100f).roundToInt() / 100f
        val s = String.format(Locale.US, "%.2f", rounded)
        return s.trimEnd('0').trimEnd('.')
    }
}
