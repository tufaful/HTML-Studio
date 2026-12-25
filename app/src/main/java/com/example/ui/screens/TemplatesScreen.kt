package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.ProjectMode
import com.example.data.model.TemplateSpec
import com.example.ui.theme.GlassActionPill
import com.example.ui.theme.GlassBadge
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LiquidGlassCard
import com.example.ui.theme.LocalGlassConfig
import com.example.ui.theme.StatusWarning

private val TEMPLATE_CATEGORIES = listOf("All", "Starter", "Web", "UI", "Frameworks")

@Composable
fun TemplatesScreen(
    templates: List<TemplateSpec>,
    selectedCategory: String,
    onSelectCategory: (String) -> Unit,
    onCreateFromTemplate: (TemplateSpec, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalGlassConfig.current
    var pendingTemplate by remember { mutableStateOf<TemplateSpec?>(null) }

    val filtered = remember(templates, selectedCategory) {
        if (selectedCategory == "All") templates else templates.filter { it.category == selectedCategory }
    }

    Box(contentAlignment = Alignment.TopCenter, modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 108.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Column(modifier = Modifier.padding(bottom = 2.dp)) {
                    Text(
                        text = "Templates",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Starter projects & multi-file layouts",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(bottom = 2.dp)
                ) {
                    items(TEMPLATE_CATEGORIES) { cat ->
                        GlassActionPill(
                            text = cat,
                            selected = cat == selectedCategory,
                            onClick = { onSelectCategory(cat) },
                            modifier = Modifier.testTag("template_filter_$cat")
                        )
                    }
                }
            }

            items(filtered, key = { it.id }) { tpl ->
                LiquidGlassCard(
                    cornerRadius = 14.dp,
                    contentPadding = PaddingValues(14.dp),
                    onClick = { pendingTemplate = tpl },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("template_card_${tpl.id}")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        TemplateThumbnail(
                            templateId = tpl.id,
                            accent = glass.accentColor,
                            isDark = glass.isDark
                        )
                        Column(
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = tpl.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (tpl.usesCdn) {
                                    GlassBadge(text = "CDN", accent = StatusWarning)
                                }
                            }
                            Text(
                                text = tpl.subtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            val fileLabel = if (tpl.mode == ProjectMode.MULTI_FILE) {
                                "${tpl.files.size} files"
                            } else {
                                "Single HTML"
                            }
                            Text(
                                text = "$fileLabel • ${tpl.category}",
                                fontFamily = JetBrainsMono,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Button(
                            onClick = { pendingTemplate = tpl },
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = glass.accentColor),
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Text(
                                text = "Use",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }

    pendingTemplate?.let { tpl ->
        var projectName by remember(tpl.id) { mutableStateOf(tpl.title) }
        AlertDialog(
            onDismissRequest = { pendingTemplate = null },
            title = { Text("Create from ${tpl.title}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = projectName,
                        onValueChange = { projectName = it },
                        label = { Text("Project name") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                pendingTemplate = null
                                onCreateFromTemplate(tpl, projectName.trim().ifEmpty { tpl.title })
                            }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("template_name_input")
                    )
                    if (tpl.usesCdn) {
                        Text(
                            text = "Note: External CDN resources require an active internet connection when previewing. Core editing works offline.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = StatusWarning
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingTemplate = null
                        onCreateFromTemplate(tpl, projectName.trim().ifEmpty { tpl.title })
                    },
                    modifier = Modifier.testTag("template_create_confirm_button")
                ) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { pendingTemplate = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun TemplateThumbnail(
    templateId: String,
    accent: Color,
    isDark: Boolean
) {
    val bg = if (isDark) Color(0xFF0F172A) else Color(0xFFF8FAFC)
    val chrome = if (isDark) Color(0xFF1E293B) else Color(0xFFE2E8F0)
    val block = if (isDark) Color(0xFF334155) else Color(0xFFCBD5E1)
    val border = if (isDark) Color(0xFF334155) else Color(0xFFCBD5E1)

    Surface(
        shape = RoundedCornerShape(8.dp),
        color = bg,
        border = BorderStroke(0.75.dp, border),
        modifier = Modifier.size(width = 74.dp, height = 58.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            // Browser mini chrome header
            drawRect(color = chrome, size = Size(w, h * 0.20f))
            val dotR = 2.2.dp.toPx()
            drawCircle(color = accent.copy(alpha = 0.85f), radius = dotR, center = Offset(w * 0.14f, h * 0.10f))
            drawCircle(color = block, radius = dotR, center = Offset(w * 0.24f, h * 0.10f))
            drawCircle(color = block, radius = dotR, center = Offset(w * 0.34f, h * 0.10f))

            val bodyTop = h * 0.27f
            val bodyH = h - bodyTop - 4.dp.toPx()
            val padX = 6.dp.toPx()
            val contentW = w - padX * 2f
            val r = CornerRadius(2.dp.toPx(), 2.dp.toPx())

            when (templateId) {
                "blank" -> {
                    drawRoundRect(block, Offset(padX + contentW * 0.12f, bodyTop + bodyH * 0.20f), Size(contentW * 0.76f, 4.dp.toPx()), r)
                    drawRoundRect(block.copy(alpha = 0.7f), Offset(padX + contentW * 0.20f, bodyTop + bodyH * 0.45f), Size(contentW * 0.60f, 3.dp.toPx()), r)
                }
                "web_trio" -> {
                    drawRoundRect(chrome, Offset(padX + contentW * 0.10f, bodyTop + 2.dp.toPx()), Size(contentW * 0.80f, bodyH - 4.dp.toPx()), r)
                    drawRoundRect(accent.copy(alpha = 0.8f), Offset(padX + contentW * 0.28f, bodyTop + bodyH * 0.56f), Size(contentW * 0.44f, 7.dp.toPx()), r)
                    drawRoundRect(block, Offset(padX + contentW * 0.22f, bodyTop + bodyH * 0.24f), Size(contentW * 0.56f, 4.dp.toPx()), r)
                }
                "multi_page" -> {
                    // Top navbar + hero + 2-column grid
                    drawRoundRect(accent.copy(alpha = 0.75f), Offset(padX, bodyTop), Size(contentW * 0.28f, 4.dp.toPx()), r)
                    drawRoundRect(block, Offset(padX + contentW * 0.45f, bodyTop), Size(contentW * 0.55f, 4.dp.toPx()), r)
                    drawRoundRect(chrome, Offset(padX, bodyTop + 8.dp.toPx()), Size(contentW, bodyH * 0.34f), r)
                    val colW = (contentW - 4.dp.toPx()) / 2f
                    val colTop = bodyTop + 8.dp.toPx() + bodyH * 0.42f
                    drawRoundRect(block.copy(alpha = 0.85f), Offset(padX, colTop), Size(colW, bodyH * 0.38f), r)
                    drawRoundRect(block.copy(alpha = 0.85f), Offset(padX + colW + 4.dp.toPx(), colTop), Size(colW, bodyH * 0.38f), r)
                }
                "notes_multi" -> {
                    // Filter chips + 2x2 note cards
                    drawRoundRect(accent.copy(alpha = 0.85f), Offset(padX, bodyTop), Size(contentW * 0.32f, 4.dp.toPx()), r)
                    drawRoundRect(block, Offset(padX + contentW * 0.38f, bodyTop), Size(contentW * 0.28f, 4.dp.toPx()), r)
                    val colW = (contentW - 4.dp.toPx()) / 2f
                    val cardH = (bodyH - 12.dp.toPx()) / 2f
                    val row1 = bodyTop + 8.dp.toPx()
                    val row2 = row1 + cardH + 3.dp.toPx()
                    drawRoundRect(chrome, Offset(padX, row1), Size(colW, cardH), r)
                    drawRoundRect(chrome, Offset(padX + colW + 4.dp.toPx(), row1), Size(colW, cardH), r)
                    drawRoundRect(chrome, Offset(padX, row2), Size(colW, cardH), r)
                    drawRoundRect(accent.copy(alpha = 0.35f), Offset(padX + colW + 4.dp.toPx(), row2), Size(colW, cardH), r)
                }
                "docs_portal" -> {
                    // Sidebar + dark code block
                    val sideW = contentW * 0.26f
                    drawRoundRect(chrome, Offset(padX, bodyTop), Size(sideW, bodyH), r)
                    val mainX = padX + sideW + 4.dp.toPx()
                    val mainW = contentW - sideW - 4.dp.toPx()
                    drawRoundRect(block, Offset(mainX, bodyTop), Size(mainW * 0.72f, 4.dp.toPx()), r)
                    drawRoundRect(Color(0xFF1E293B), Offset(mainX, bodyTop + 8.dp.toPx()), Size(mainW, bodyH * 0.56f), r)
                    drawRoundRect(accent.copy(alpha = 0.85f), Offset(mainX + 4.dp.toPx(), bodyTop + 13.dp.toPx()), Size(mainW * 0.55f, 3.dp.toPx()), r)
                }
                "portfolio" -> {
                    // Avatar + hero + 2 cards
                    drawCircle(accent.copy(alpha = 0.85f), radius = 5.dp.toPx(), center = Offset(padX + 6.dp.toPx(), bodyTop + 6.dp.toPx()))
                    drawRoundRect(block, Offset(padX + 16.dp.toPx(), bodyTop + 3.dp.toPx()), Size(contentW - 18.dp.toPx(), 4.dp.toPx()), r)
                    val colW = (contentW - 4.dp.toPx()) / 2f
                    drawRoundRect(chrome, Offset(padX, bodyTop + 16.dp.toPx()), Size(colW, bodyH - 16.dp.toPx()), r)
                    drawRoundRect(chrome, Offset(padX + colW + 4.dp.toPx(), bodyTop + 16.dp.toPx()), Size(colW, bodyH - 16.dp.toPx()), r)
                }
                "landing" -> {
                    // Full hero + CTA button
                    drawRoundRect(block, Offset(padX + contentW * 0.14f, bodyTop + 3.dp.toPx()), Size(contentW * 0.72f, 5.dp.toPx()), r)
                    drawRoundRect(block.copy(alpha = 0.65f), Offset(padX + contentW * 0.22f, bodyTop + 12.dp.toPx()), Size(contentW * 0.56f, 3.dp.toPx()), r)
                    drawRoundRect(accent, Offset(padX + contentW * 0.30f, bodyTop + 20.dp.toPx()), Size(contentW * 0.40f, 7.dp.toPx()), r)
                }
                "responsive" -> {
                    // 3-column adaptive grid
                    val gap = 3.dp.toPx()
                    val colW = (contentW - gap * 2f) / 3f
                    for (i in 0..2) {
                        val cx = padX + i * (colW + gap)
                        drawRoundRect(if (i == 0) accent.copy(alpha = 0.35f) else chrome, Offset(cx, bodyTop + 2.dp.toPx()), Size(colW, bodyH - 4.dp.toPx()), r)
                    }
                }
                "login" -> {
                    // Centered form card
                    val cardW = contentW * 0.62f
                    val cardX = padX + (contentW - cardW) / 2f
                    drawRoundRect(chrome, Offset(cardX, bodyTop + 2.dp.toPx()), Size(cardW, bodyH - 4.dp.toPx()), r)
                    drawRoundRect(bg, Offset(cardX + 5.dp.toPx(), bodyTop + 7.dp.toPx()), Size(cardW - 10.dp.toPx(), 5.dp.toPx()), r)
                    drawRoundRect(bg, Offset(cardX + 5.dp.toPx(), bodyTop + 15.dp.toPx()), Size(cardW - 10.dp.toPx(), 5.dp.toPx()), r)
                    drawRoundRect(accent, Offset(cardX + 5.dp.toPx(), bodyTop + 24.dp.toPx()), Size(cardW - 10.dp.toPx(), 6.dp.toPx()), r)
                }
                "dashboard" -> {
                    // KPI strip + bar chart
                    val gap = 3.dp.toPx()
                    val kpiW = (contentW - gap * 2f) / 3f
                    for (i in 0..2) {
                        drawRoundRect(chrome, Offset(padX + i * (kpiW + gap), bodyTop), Size(kpiW, 9.dp.toPx()), r)
                    }
                    val barBase = bodyTop + bodyH
                    val bars = listOf(0.32f, 0.56f, 0.42f, 0.64f)
                    val barW = (contentW - gap * 3f) / 4f
                    bars.forEachIndexed { idx, frac ->
                        val bh = (bodyH - 13.dp.toPx()) * frac
                        drawRoundRect(
                            color = if (idx == 3) accent else block,
                            topLeft = Offset(padX + idx * (barW + gap), barBase - bh),
                            size = Size(barW, bh),
                            cornerRadius = r
                        )
                    }
                }
                else -> {
                    // Bootstrap / Tailwind starter card
                    drawRoundRect(accent.copy(alpha = 0.78f), Offset(padX, bodyTop), Size(contentW * 0.45f, 5.dp.toPx()), r)
                    drawRoundRect(chrome, Offset(padX, bodyTop + 9.dp.toPx()), Size(contentW, bodyH - 11.dp.toPx()), r)
                    drawRoundRect(block, Offset(padX + 5.dp.toPx(), bodyTop + 14.dp.toPx()), Size(contentW * 0.65f, 3.dp.toPx()), r)
                }
            }
        }
    }
}
