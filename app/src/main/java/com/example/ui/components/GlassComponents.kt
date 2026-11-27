package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.CyanHighlight
import com.example.ui.theme.GlassBorderDark
import com.example.ui.theme.IncognitoViolet
import com.example.ui.theme.IndigoBright
import com.example.ui.theme.IndigoPrimary
import com.example.ui.theme.LocalGlassFrostIntensity
import com.example.ui.theme.ObsidianCardBase
import com.example.ui.theme.RatingGold
import com.example.ui.theme.TabularMonoSmall
import com.example.ui.theme.TextPure
import com.example.ui.theme.TextSecondary

/**
 * Adds Android TV D-Pad focus visuals (indigo focus ring + smooth spring scale)
 * and ripple click behavior for both touch and remote controls.
 */
fun Modifier.tvGlassFocusable(
    shape: Shape = RoundedCornerShape(14.dp),
    focusScale: Float = 1.04f,
    onFocusStateChanged: ((Boolean) -> Unit)? = null,
    onClick: () -> Unit
): Modifier = composed {
    var isFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isFocused) focusScale else 1f,
        animationSpec = spring(dampingRatio = 0.75f, stiffness = 420f),
        label = "tv_focus_scale"
    )
    val interactionSource = remember { MutableInteractionSource() }

    this
        .scale(scale)
        .clip(shape)
        .onFocusChanged { state ->
            isFocused = state.isFocused
            onFocusStateChanged?.invoke(state.isFocused)
        }
        .then(
            if (isFocused) {
                Modifier.border(
                    width = 2.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(IndigoBright, IndigoPrimary, CyanHighlight)
                    ),
                    shape = shape
                )
            } else {
                Modifier
            }
        )
        .clickable(
            interactionSource = interactionSource,
            indication = ripple(color = IndigoBright),
            role = Role.Button,
            onClick = onClick
        )
        .focusable(interactionSource = interactionSource)
}

/**
 * Translucent Obsidian Frosted-Glass container with top specular sheen hairline
 * and subtle glass border that adapts to user's Frost Intensity setting.
 */
@Composable
fun FrostedGlassPanel(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(18.dp),
    tintColor: Color = ObsidianCardBase,
    borderColor: Color? = null,
    showSpecularSheen: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    content: @Composable BoxScope.() -> Unit
) {
    val frost = LocalGlassFrostIntensity.current
    val resolvedBorder = borderColor ?: Color.White.copy(alpha = frost.borderAlpha)
    val fillBrush = Brush.verticalGradient(
        colors = listOf(
            tintColor.copy(alpha = (frost.fillAlpha + 0.08f).coerceAtMost(0.94f)),
            tintColor.copy(alpha = frost.fillAlpha)
        )
    )

    Box(
        modifier = modifier
            .clip(shape)
            .background(fillBrush, shape)
            .border(width = 1.dp, color = resolvedBorder, shape = shape)
            .then(
                if (showSpecularSheen) {
                    Modifier.drawWithContent {
                        drawContent()
                        // Subtle top specular hairline sheen
                        drawLine(
                            brush = Brush.horizontalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color.White.copy(alpha = 0.34f),
                                    Color.White.copy(alpha = 0.16f),
                                    Color.Transparent
                                )
                            ),
                            start = Offset(size.width * 0.08f, 1f),
                            end = Offset(size.width * 0.92f, 1f),
                            strokeWidth = 1.25f
                        )
                    }
                } else {
                    Modifier
                }
            )
            .padding(contentPadding),
        content = content
    )
}

@Composable
fun GlassActionButton(
    text: String,
    icon: ImageVector? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    primary: Boolean = false,
    accentColor: Color = IndigoPrimary,
    minHeight: Dp = 48.dp
) {
    val shape = RoundedCornerShape(14.dp)
    val frost = LocalGlassFrostIntensity.current
    val bgBrush = if (primary) {
        Brush.horizontalGradient(listOf(accentColor, IndigoBright.copy(alpha = 0.9f)))
    } else {
        Brush.verticalGradient(
            listOf(
                ObsidianCardBase.copy(alpha = (frost.fillAlpha + 0.12f).coerceAtMost(0.92f)),
                ObsidianCardBase.copy(alpha = frost.fillAlpha)
            )
        )
    }

    Box(
        modifier = modifier
            .defaultMinSize(minHeight = minHeight)
            .tvGlassFocusable(shape = shape, onClick = onClick)
            .background(bgBrush, shape)
            .border(
                width = 1.dp,
                color = if (primary) IndigoBright.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.18f),
                shape = shape
            )
            .padding(horizontal = 18.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = TextPure,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = TextPure,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun GlassIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = TextPure,
    containerColor: Color = ObsidianCardBase,
    size: Dp = 48.dp
) {
    val frost = LocalGlassFrostIntensity.current
    Box(
        modifier = modifier
            .size(size)
            .tvGlassFocusable(shape = CircleShape, focusScale = 1.08f, onClick = onClick)
            .background(containerColor.copy(alpha = frost.fillAlpha), CircleShape)
            .border(1.dp, Color.White.copy(alpha = 0.18f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(22.dp)
        )
    }
}

@Composable
fun GlassFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null
) {
    val shape = RoundedCornerShape(12.dp)
    val frost = LocalGlassFrostIntensity.current
    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 40.dp)
            .tvGlassFocusable(shape = shape, focusScale = 1.05f, onClick = onClick)
            .background(
                color = if (selected) IndigoPrimary.copy(alpha = 0.28f) else ObsidianCardBase.copy(alpha = frost.fillAlpha),
                shape = shape
            )
            .border(
                width = 1.dp,
                color = if (selected) IndigoPrimary else GlassBorderDark,
                shape = shape
            )
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = if (selected) IndigoBright else TextSecondary,
                    modifier = Modifier.size(15.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) TextPure else TextSecondary,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
fun QualityBadge(
    text: String,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false
) {
    val accent = when {
        text.contains("4K", ignoreCase = true) || text.contains("2160", ignoreCase = true) -> RatingGold
        text.contains("HDR", ignoreCase = true) || text.contains("DV", ignoreCase = true) -> CyanHighlight
        text.contains("HLS", ignoreCase = true) || highlighted -> IndigoBright
        else -> TextSecondary
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(6.dp),
        color = accent.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
    ) {
        Text(
            text = text,
            style = TabularMonoSmall.copy(fontWeight = FontWeight.Bold),
            color = if (accent == TextSecondary) TextPure else accent,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
        )
    }
}

@Composable
fun IncognitoPill(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.tvGlassFocusable(shape = RoundedCornerShape(50), onClick = onClick),
        shape = RoundedCornerShape(50),
        color = IncognitoViolet.copy(alpha = 0.22f),
        border = BorderStroke(1.dp, IncognitoViolet.copy(alpha = 0.65f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = Icons.Default.VisibilityOff,
                contentDescription = "Incognito active",
                tint = IncognitoViolet,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = "Incognito",
                style = MaterialTheme.typography.labelMedium,
                color = TextPure,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
fun GlassRowSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    trailing: (@Composable RowScope.() -> Unit)? = null
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(width = 3.dp, height = 18.dp)
                    .background(
                        Brush.verticalGradient(listOf(IndigoBright, IndigoPrimary)),
                        RoundedCornerShape(4.dp)
                    )
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = TextPure,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (trailing != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                content = trailing
            )
        }
    }
}
