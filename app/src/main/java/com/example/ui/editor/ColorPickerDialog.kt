package com.example.ui.editor

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalGlassConfig
import kotlin.math.roundToInt

/**
 * Light-mode CSS Color Picker dialog supporting HEX, RGB/RGBA, and HSL/HSLA formats
 * with live alpha swatch preview, sliders, direct HEX validation, and preset swatches.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ColorPickerDialog(
    initialHex: String = "#0A84FF",
    initialFormatMode: ColorFormatMode = ColorFormatMode.HEX,
    isReplacing: Boolean = false,
    onDismiss: () -> Unit,
    onInsert: (String) -> Unit
) {
    val glass = LocalGlassConfig.current
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current

    val initial = remember(initialHex) { ColorFormats.parseAny(initialHex) ?: RgbaColor(10, 132, 255, 1f) }
    val initialHsl = remember(initial) { ColorFormats.rgbaToHsl(initial) }

    var formatMode by remember(initialFormatMode) { mutableStateOf(initialFormatMode) }
    var rgba by remember { mutableStateOf(initial) }
    var hue by remember { mutableFloatStateOf(initialHsl.h) }
    var sat by remember { mutableFloatStateOf(initialHsl.s) }
    var light by remember { mutableFloatStateOf(initialHsl.l) }
    var colorText by remember { mutableStateOf(ColorFormats.format(initial, initialFormatMode)) }
    var colorError by remember { mutableStateOf<String?>(null) }

    val formattedOutput = ColorFormats.format(rgba, formatMode)
    val previewColor = Color(rgba.red, rgba.green, rgba.blue, (rgba.alpha * 255f).roundToInt())

    fun syncFromRgba(next: RgbaColor, syncHsl: Boolean = true, mode: ColorFormatMode = formatMode) {
        rgba = next
        if (syncHsl) {
            val hsl = ColorFormats.rgbaToHsl(next)
            hue = hsl.h
            sat = hsl.s
            light = hsl.l
        }
        colorText = ColorFormats.format(next, mode)
        colorError = null
    }

    fun syncFromHsl(h: Float, s: Float, l: Float, a: Float) {
        hue = h
        sat = s
        light = l
        val next = ColorFormats.hslToRgba(HslColor(h, s, l, a))
        rgba = next
        colorText = ColorFormats.format(next, formatMode)
        colorError = null
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = Color.White,
            border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
            shadowElevation = 16.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp)
            ) {
                Text(
                    text = "CSS Color Picker",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color(0xFF0F172A)
                )

                // Live swatch over alpha checkerboard
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .border(1.dp, Color(0xFFCBD5E1), RoundedCornerShape(14.dp))
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val cell = 10.dp.toPx()
                        val cols = (size.width / cell).toInt() + 1
                        val rows = (size.height / cell).toInt() + 1
                        for (r in 0..rows) {
                            for (c in 0..cols) {
                                val shade = if ((r + c) % 2 == 0) Color(0xFFF1F5F9) else Color(0xFFCBD5E1)
                                drawRect(shade, Offset(c * cell, r * cell), Size(cell, cell))
                            }
                        }
                        drawRect(previewColor)
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color.White.copy(alpha = 0.90f),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(6.dp)
                    ) {
                        Text(
                            text = formattedOutput,
                            fontFamily = JetBrainsMono,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF0F172A),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                // Format mode selector: HEX | RGB | HSL
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    ColorFormatMode.entries.forEach { mode ->
                        val selected = mode == formatMode
                        Surface(
                            onClick = {
                                formatMode = mode
                                colorText = ColorFormats.format(rgba, mode)
                                colorError = null
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) glass.accentColor else Color(0xFFF1F5F9),
                            border = BorderStroke(1.dp, if (selected) glass.accentColor else Color(0xFFCBD5E1)),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("color_format_${mode.name.lowercase()}")
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 10.dp)) {
                                Text(
                                    text = mode.label,
                                    fontFamily = JetBrainsMono,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) Color.White else Color(0xFF0F172A)
                                )
                            }
                        }
                    }
                }

                // Direct HEX / RGB / HSL input with validation
                OutlinedTextField(
                    value = colorText,
                    onValueChange = { next ->
                        colorText = next
                        val parsed = ColorFormats.parseAny(next)
                        if (parsed != null) {
                            rgba = parsed
                            val hsl = ColorFormats.rgbaToHsl(parsed)
                            hue = hsl.h
                            sat = hsl.s
                            light = hsl.l
                            val trimmed = next.trim()
                            formatMode = when {
                                trimmed.startsWith("rgb", ignoreCase = true) -> ColorFormatMode.RGB
                                trimmed.startsWith("hsl", ignoreCase = true) -> ColorFormatMode.HSL
                                trimmed.startsWith("#") -> ColorFormatMode.HEX
                                else -> formatMode
                            }
                            colorError = null
                        } else {
                            colorError = "Enter HEX, rgb(r,g,b), or hsl(h,s%,l%)"
                        }
                    },
                    label = { Text("Color value (HEX / RGB / HSL)", color = Color(0xFF475569)) },
                    isError = colorError != null,
                    supportingText = colorError?.let { msg -> { Text(msg, color = Color(0xFFB91C1C)) } },
                    textStyle = TextStyle(fontFamily = JetBrainsMono, color = Color(0xFF0F172A)),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.None,
                        autoCorrectEnabled = false
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color(0xFF0F172A),
                        unfocusedTextColor = Color(0xFF0F172A),
                        focusedContainerColor = Color(0xFFF8FAFC),
                        unfocusedContainerColor = Color(0xFFF8FAFC),
                        focusedBorderColor = glass.accentColor,
                        unfocusedBorderColor = Color(0xFFCBD5E1),
                        cursorColor = glass.accentColor
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("color_hex_input")
                )

                // Sliders matching selected format
                if (formatMode == ColorFormatMode.RGB) {
                    ChannelSlider("Red", rgba.red.toFloat(), 0f..255f, rgba.red.toString(), Color(0xFFEF4444)) {
                        syncFromRgba(rgba.copy(r = it.roundToInt()))
                    }
                    ChannelSlider("Green", rgba.green.toFloat(), 0f..255f, rgba.green.toString(), Color(0xFF10B981)) {
                        syncFromRgba(rgba.copy(g = it.roundToInt()))
                    }
                    ChannelSlider("Blue", rgba.blue.toFloat(), 0f..255f, rgba.blue.toString(), Color(0xFF3B82F6)) {
                        syncFromRgba(rgba.copy(b = it.roundToInt()))
                    }
                } else {
                    // Hue bar gradient indicator above slider
                    Column {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Hue", style = MaterialTheme.typography.labelSmall, color = Color(0xFF475569))
                            Text("${hue.roundToInt()}°", fontFamily = JetBrainsMono, style = MaterialTheme.typography.labelSmall, color = Color(0xFF0F172A))
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(
                                            Color.Red, Color.Yellow, Color.Green,
                                            Color.Cyan, Color.Blue, Color.Magenta, Color.Red
                                        )
                                    )
                                )
                        )
                        Slider(
                            value = hue,
                            onValueChange = { syncFromHsl(it, sat, light, rgba.alpha) },
                            valueRange = 0f..360f,
                            colors = SliderDefaults.colors(thumbColor = glass.accentColor, activeTrackColor = Color.Transparent, inactiveTrackColor = Color.Transparent)
                        )
                    }
                    ChannelSlider("Saturation", sat, 0f..100f, "${sat.roundToInt()}%", glass.accentColor) {
                        syncFromHsl(hue, it, light, rgba.alpha)
                    }
                    ChannelSlider("Lightness", light, 0f..100f, "${light.roundToInt()}%", glass.accentColor) {
                        syncFromHsl(hue, sat, it, rgba.alpha)
                    }
                }
                ChannelSlider("Alpha", rgba.alpha * 100f, 0f..100f, "${(rgba.alpha * 100f).roundToInt()}%", Color(0xFF475569)) {
                    syncFromRgba(rgba.copy(a = (it / 100f).coerceIn(0f, 1f)), syncHsl = false)
                }

                // Quick presets
                Text("Quick Swatches", style = MaterialTheme.typography.labelSmall, color = Color(0xFF475569))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    ColorFormats.PRESET_HEX.forEach { hex ->
                        val parsed = ColorFormats.parseHex(hex) ?: return@forEach
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { syncFromRgba(parsed) }
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(parsed.red, parsed.green, parsed.blue))
                                    .border(1.dp, Color(0xFFCBD5E1), RoundedCornerShape(8.dp))
                            )
                        }
                    }
                }

                // Actions
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel", color = Color(0xFF475569))
                    }
                    Spacer(Modifier.weight(1f))
                    OutlinedButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(formattedOutput))
                            Toast.makeText(context, "Copied $formattedOutput", Toast.LENGTH_SHORT).show()
                        },
                        enabled = colorError == null,
                        border = BorderStroke(1.dp, Color(0xFFCBD5E1))
                    ) {
                        Icon(Icons.Rounded.ContentCopy, null, tint = Color(0xFF0F172A), modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Copy", color = Color(0xFF0F172A))
                    }
                    Button(
                        onClick = { onInsert(formattedOutput) },
                        enabled = colorError == null,
                        colors = ButtonDefaults.buttonColors(containerColor = glass.accentColor),
                        modifier = Modifier.testTag("color_insert_button")
                    ) {
                        Text(if (isReplacing) "Replace" else "Insert")
                    }
                }
            }
        }
    }
}

@Composable
private fun ChannelSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    display: String,
    tint: Color,
    onChange: (Float) -> Unit
) {
    Column {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = Color(0xFF475569))
            Text(display, fontFamily = JetBrainsMono, style = MaterialTheme.typography.labelSmall, color = Color(0xFF0F172A))
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = tint,
                activeTrackColor = tint,
                inactiveTrackColor = Color(0xFFE2E8F0)
            )
        )
    }
}
