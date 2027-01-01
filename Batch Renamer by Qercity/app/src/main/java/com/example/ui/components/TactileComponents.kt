package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AppTheme

/**
 * Draws soft dual shadows (bright upper-left lift + soft lower-right drop)
 * without requiring expensive off-screen real-time blur passes.
 */
fun Modifier.dualShadowSurface(
    cornerRadius: Dp = 24.dp,
    shadowElevation: Dp = 8.dp,
    fillColor: Color,
    lightShadowColor: Color,
    darkShadowColor: Color,
    borderColor: Color = Color.Transparent,
    borderWidth: Dp = 1.dp
): Modifier = this
    .drawBehind {
        val radiusPx = cornerRadius.toPx()
        val offsetPx = (shadowElevation * 0.48f).toPx()
        val blurPx = (shadowElevation * 1.15f).toPx()

        drawIntoCanvas { canvas ->
            // Lower-right ambient shadow
            val darkPaint = Paint().apply {
                color = darkShadowColor
            }
            val fwDark = darkPaint.asFrameworkPaint()
            fwDark.isAntiAlias = true
            fwDark.color = darkShadowColor.toArgb()
            fwDark.setShadowLayer(blurPx, offsetPx, offsetPx, darkShadowColor.toArgb())
            canvas.drawRoundRect(
                left = 0f,
                top = 0f,
                right = size.width,
                bottom = size.height,
                radiusX = radiusPx,
                radiusY = radiusPx,
                paint = darkPaint
            )

            // Upper-left soft highlight shadow
            val lightPaint = Paint().apply {
                color = lightShadowColor
            }
            val fwLight = lightPaint.asFrameworkPaint()
            fwLight.isAntiAlias = true
            fwLight.color = Color.Transparent.toArgb()
            fwLight.setShadowLayer(blurPx * 0.75f, -offsetPx * 0.7f, -offsetPx * 0.7f, lightShadowColor.toArgb())
            canvas.drawRoundRect(
                left = 0f,
                top = 0f,
                right = size.width,
                bottom = size.height,
                radiusX = radiusPx,
                radiusY = radiusPx,
                paint = lightPaint
            )
        }

        drawRoundRect(
            color = fillColor,
            cornerRadius = CornerRadius(radiusPx, radiusPx)
        )
    }
    .clip(RoundedCornerShape(cornerRadius))
    .then(
        if (borderColor != Color.Transparent) {
            Modifier.border(borderWidth, borderColor, RoundedCornerShape(cornerRadius))
        } else {
            Modifier
        }
    )

/**
 * Raised card used for rule cards, list containers, settings blocks, and history batches.
 */
@Composable
fun RaisedCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    elevation: Dp = 7.dp,
    backgroundColor: Color = AppTheme.palette.surface,
    borderColor: Color = AppTheme.palette.borderSubtle,
    content: @Composable BoxScope.() -> Unit
) {
    val palette = AppTheme.palette
    Box(
        modifier = modifier.dualShadowSurface(
            cornerRadius = cornerRadius,
            shadowElevation = elevation,
            fillColor = backgroundColor,
            lightShadowColor = palette.shadowLight,
            darkShadowColor = palette.shadowDark,
            borderColor = borderColor,
            borderWidth = 1.dp
        ),
        content = content
    )
}

/**
 * Lightweight translucent surface with a crisp thin highlight border.
 * Reserved exclusively for the bottom navigation bar, dialogs, and top header cards.
 */
@Composable
fun TranslucentPanel(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 26.dp,
    elevation: Dp = 10.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val palette = AppTheme.palette
    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .drawBehind {
                val radiusPx = cornerRadius.toPx()
                val offsetPx = (elevation * 0.4f).toPx()
                val blurPx = (elevation * 1.1f).toPx()
                drawIntoCanvas { canvas ->
                    val shadowPaint = Paint()
                    val fw = shadowPaint.asFrameworkPaint()
                    fw.isAntiAlias = true
                    fw.color = Color.Transparent.toArgb()
                    fw.setShadowLayer(blurPx, 0f, offsetPx, palette.shadowDark.toArgb())
                    canvas.drawRoundRect(0f, 0f, size.width, size.height, radiusPx, radiusPx, shadowPaint)
                }
            }
            .clip(shape)
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(palette.translucentTop, palette.translucentBottom)
                ),
                shape = shape
            )
            .border(
                width = 1.1.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        palette.borderHighlight,
                        palette.borderSubtle,
                        palette.borderHighlight.copy(alpha = if (palette.isDark) 0.16f else 0.55f)
                    ),
                    start = Offset.Zero,
                    end = Offset(400f, 300f)
                ),
                shape = shape
            ),
        content = content
    )
}

enum class TactileButtonStyle {
    PrimaryYellow,
    SecondaryRaised,
    DarkInk,
    DangerSoft,
    SubtleFlat
}

/**
 * Custom rounded button with gentle dual shadow and soft press compression.
 * Guarantees at least a 48.dp touch target and strictly keeps black text on yellow.
 */
@Composable
fun TactileButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: TactileButtonStyle = TactileButtonStyle.PrimaryYellow,
    enabled: Boolean = true,
    cornerRadius: Dp = 20.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
    hapticOnPress: Boolean = false,
    content: @Composable RowScope.() -> Unit
) {
    val palette = AppTheme.palette
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.96f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = 0.72f),
        label = "button_press_scale"
    )

    val containerColor = when (style) {
        TactileButtonStyle.PrimaryYellow -> if (!enabled) palette.surfaceInset else if (pressed) palette.yellowPressed else palette.yellow
        TactileButtonStyle.SecondaryRaised -> if (!enabled) palette.surfaceInset else palette.surface
        TactileButtonStyle.DarkInk -> if (!enabled) palette.surfaceInset else palette.ink
        TactileButtonStyle.DangerSoft -> if (!enabled) palette.surfaceInset else palette.errorBg
        TactileButtonStyle.SubtleFlat -> Color.Transparent
    }

    val contentColor = when {
        !enabled -> palette.inkMuted.copy(alpha = 0.6f)
        style == TactileButtonStyle.PrimaryYellow -> palette.onYellow
        style == TactileButtonStyle.DarkInk -> palette.canvas
        style == TactileButtonStyle.DangerSoft -> palette.errorInk
        else -> palette.ink
    }

    val borderColor = when {
        !enabled -> palette.borderSubtle
        style == TactileButtonStyle.PrimaryYellow -> palette.onYellow.copy(alpha = 0.14f)
        style == TactileButtonStyle.SecondaryRaised -> palette.borderSubtle
        style == TactileButtonStyle.DangerSoft -> palette.errorInk.copy(alpha = 0.25f)
        style == TactileButtonStyle.SubtleFlat -> palette.borderSubtle
        else -> Color.Transparent
    }

    val shadowDepth = if (style == TactileButtonStyle.SubtleFlat || !enabled || pressed) 0.dp else 5.dp
    val shape: Shape = RoundedCornerShape(cornerRadius)

    Box(
        modifier = modifier
            .scale(scale)
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .then(
                if (shadowDepth > 0.dp) {
                    Modifier.dualShadowSurface(
                        cornerRadius = cornerRadius,
                        shadowElevation = shadowDepth,
                        fillColor = containerColor,
                        lightShadowColor = palette.shadowLight,
                        darkShadowColor = palette.shadowDark,
                        borderColor = borderColor,
                        borderWidth = 1.dp
                    )
                } else {
                    Modifier
                        .clip(shape)
                        .background(containerColor, shape)
                        .border(1.dp, borderColor, shape)
                }
            )
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = if (style == TactileButtonStyle.PrimaryYellow) palette.onYellow else palette.ink),
                enabled = enabled,
                role = Role.Button,
                onClick = {
                    if (hapticOnPress) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                }
            )
            .padding(contentPadding),
        contentAlignment = Alignment.Center
    ) {
        CompositionLocalProvider(LocalContentColor provides contentColor) {
            ProvideTextStyle(MaterialTheme.typography.labelLarge) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                    content = content
                )
            }
        }
    }
}

/**
 * Custom raised pill toggle switch with smooth thumb slide.
 * Reserves a full 48.dp tall touch target.
 */
@Composable
fun TactileToggle(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val palette = AppTheme.palette
    val trackColor by animateColorAsState(
        targetValue = if (checked) palette.yellow else palette.surfaceInset,
        animationSpec = tween(durationMillis = 210),
        label = "toggle_track"
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 24.dp else 4.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMedium, dampingRatio = 0.72f),
        label = "toggle_thumb"
    )
    val thumbColor = if (checked) palette.onYellow else palette.ink.copy(alpha = if (enabled) 0.78f else 0.35f)
    val borderColor = if (checked) palette.onYellow.copy(alpha = 0.18f) else palette.borderSubtle

    Box(
        modifier = modifier
            .defaultMinSize(minWidth = 54.dp, minHeight = 48.dp)
            .clickable(
                enabled = enabled,
                role = Role.Switch,
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = false, radius = 26.dp),
                onClick = { onCheckedChange(!checked) }
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .width(52.dp)
                .height(30.dp)
                .clip(CircleShape)
                .background(trackColor)
                .border(1.dp, borderColor, CircleShape)
        ) {
            Box(
                modifier = Modifier
                    .offset(x = thumbOffset, y = 3.dp)
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(thumbColor)
            )
        }
    }
}

/**
 * Custom rounded checkbox with a guaranteed 48.dp touch target.
 */
@Composable
fun TactileCheckbox(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = AppTheme.palette
    val bg by animateColorAsState(
        targetValue = if (checked) palette.yellow else palette.surfaceInset,
        animationSpec = tween(durationMillis = 180),
        label = "checkbox_bg"
    )
    val border = if (checked) palette.onYellow.copy(alpha = 0.25f) else palette.ink.copy(alpha = 0.28f)

    Box(
        modifier = modifier
            .size(48.dp)
            .clickable(
                role = Role.Checkbox,
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = false, radius = 22.dp),
                onClick = { onCheckedChange(!checked) }
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(bg)
                .border(1.5.dp, border, RoundedCornerShape(8.dp)),
            contentAlignment = Alignment.Center
        ) {
            if (checked) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = palette.onYellow,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

/**
 * Compact yellow-accented badge keeping strict black text on yellow.
 */
@Composable
fun YellowPillBadge(
    content: @Composable RowScope.() -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = AppTheme.palette.yellow,
    contentColor: Color = AppTheme.palette.onYellow
) {
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(containerColor)
            .border(1.dp, contentColor.copy(alpha = 0.14f), CircleShape)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CompositionLocalProvider(LocalContentColor provides contentColor) {
            ProvideTextStyle(MaterialTheme.typography.labelMedium, content = {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    content = content
                )
            })
        }
    }
}

@Composable
fun SectionDivider(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(AppTheme.palette.borderSubtle)
    )
}
