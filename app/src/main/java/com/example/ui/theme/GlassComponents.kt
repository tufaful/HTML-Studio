package com.example.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R

/**
 * Ambient Liquid Glass backdrop rendering subtle flowing glass mesh art behind frosted panels.
 */
@Composable
fun LiquidGlassBackdrop(
    modifier: Modifier = Modifier,
    showArtwork: Boolean = true,
    content: @Composable BoxScope.() -> Unit
) {
    val glass = LocalGlassConfig.current
    val baseColor = MaterialTheme.colorScheme.background
    val artRes = if (glass.isDark) {
        R.drawable.img_liquid_glass_hero_dark_1798107010411
    } else {
        R.drawable.img_liquid_glass_hero_light_1798107008647
    }
    val previewPainter = if (LocalInspectionMode.current) painterResource(artRes) else null

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(baseColor)
    ) {
        if (showArtwork) {
            AsyncImage(
                model = artRes,
                contentDescription = null,
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                alpha = if (glass.isDark) 0.34f else 0.42f,
                modifier = Modifier.fillMaxSize()
            )
            // Subtle directional ambient tint for depth without visual noise
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                glass.accentColor.copy(alpha = if (glass.isDark) 0.08f else 0.04f),
                                baseColor.copy(alpha = if (glass.isDark) 0.55f else 0.65f)
                            )
                        )
                    )
            )
        }
        content()
    }
}

/**
 * Disciplined surface card with crisp 0.75dp hairline border and restrained elevation.
 */
@Composable
fun LiquidGlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 14.dp,
    contentPadding: PaddingValues = PaddingValues(14.dp),
    tintedFill: Color? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val glass = LocalGlassConfig.current
    val shape = RoundedCornerShape(cornerRadius)
    val borderColor = if (glass.isDark) {
        Color.White.copy(alpha = 0.10f)
    } else {
        Color(0xFF0F172A).copy(alpha = 0.09f)
    }
    val fillColor = tintedFill ?: if (glass.isDark) {
        glass.cardFill.copy(alpha = (glass.transparency + 0.08f).coerceAtMost(0.96f))
    } else {
        Color.White.copy(alpha = (glass.transparency + 0.14f).coerceAtMost(0.98f))
    }
    val baseModifier = modifier
        .shadow(
            elevation = if (glass.isDark) 4.dp else 2.dp,
            shape = shape,
            ambientColor = Color.Black.copy(alpha = if (glass.isDark) 0.25f else 0.06f),
            spotColor = Color.Black.copy(alpha = if (glass.isDark) 0.20f else 0.04f)
        )
        .clip(shape)
        .background(fillColor)
        .border(BorderStroke(0.75.dp, borderColor), shape)
        .let { m ->
            if (onClick != null) m.clickable(onClick = onClick) else m
        }

    Column(
        modifier = baseModifier.padding(contentPadding),
        content = content
    )
}

/**
 * Compact status pill with minimal hairline stroke.
 */
@Composable
fun GlassBadge(
    text: String,
    accent: Color = LocalGlassConfig.current.accentColor,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(6.dp),
        color = accent.copy(alpha = 0.12f),
        border = BorderStroke(0.5.dp, accent.copy(alpha = 0.28f))
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = if (LocalGlassConfig.current.isDark) accent.copy(alpha = 0.95f) else accent,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
        )
    }
}

/**
 * File extension badge with crisp monospace typography.
 */
@Composable
fun FileTypeChip(
    extension: String,
    modifier: Modifier = Modifier
) {
    val (label, color) = when (extension.lowercase()) {
        "html", "htm" -> "HTML" to BadgeHtml
        "css", "scss" -> "CSS" to BadgeCss
        "js", "mjs", "jsx", "ts" -> "JS" to BadgeJs
        "json" -> "JSON" to BadgeJson
        "md", "markdown" -> "MD" to BadgeMd
        "png", "jpg", "jpeg", "webp", "gif", "svg" -> "IMG" to BadgeAsset
        "ttf", "otf", "woff", "woff2" -> "FONT" to StatusInfo
        else -> extension.uppercase().take(4).ifEmpty { "FILE" } to InkDarkSecondary
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(color.copy(alpha = 0.14f))
            .padding(horizontal = 7.dp, vertical = 3.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = color
        )
    }
}

/**
 * Tactile segmented pill honoring 48.dp minimum touch target accessibility.
 */
@Composable
fun GlassActionPill(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leading: (@Composable () -> Unit)? = null,
    selected: Boolean = false
) {
    val glass = LocalGlassConfig.current
    val shape = RoundedCornerShape(10.dp)
    val bg = if (selected) glass.accentColor else {
        if (glass.isDark) Color.White.copy(alpha = 0.06f) else Color.White.copy(alpha = 0.85f)
    }
    val fg = if (selected) Color.White else MaterialTheme.colorScheme.onSurface
    val stroke = if (selected) glass.accentColor else {
        if (glass.isDark) Color.White.copy(alpha = 0.12f) else Color(0xFFCBD5E1)
    }
    Surface(
        onClick = onClick,
        modifier = modifier.minimumInteractiveComponentSize(),
        shape = shape,
        color = bg,
        contentColor = fg,
        border = BorderStroke(0.75.dp, stroke)
    ) {
        androidx.compose.foundation.layout.Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp)
        ) {
            if (leading != null) {
                leading()
                androidx.compose.foundation.layout.Spacer(Modifier.padding(end = 6.dp))
            }
            Text(text = text, style = MaterialTheme.typography.labelLarge)
        }
    }
}
